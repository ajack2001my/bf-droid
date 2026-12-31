package com.bfdroid.app;

import java.util.ArrayDeque;

public class BrainfuckInterpreter implements Runnable {

    public interface Listener {
        void onOutput(char c);
        void onWaitingForInput(boolean waiting);
        void onFinished(String message);
    }

    private static final int ARRAY_SIZE = 30000;
    private static final String COMMANDS = "<>+-.,[]#";

    private final String source;
    private final boolean debug;
    private final Listener listener;
    private final Object lock = new Object();
    private final ArrayDeque<Integer> input = new ArrayDeque<>();
    private volatile boolean paused;
    private volatile boolean stopped;

    public BrainfuckInterpreter(String source, boolean debug, Listener listener) {
        this.source = source;
        this.debug = debug;
        this.listener = listener;
    }

    public void addInput(char c) {
        synchronized (lock) {
            input.addLast((int) c & 0xFF);
            lock.notifyAll();
        }
    }

    public boolean isPaused() {
        return paused;
    }

    public void setPaused(boolean value) {
        synchronized (lock) {
            paused = value;
            lock.notifyAll();
        }
    }

    public void stop() {
        synchronized (lock) {
            stopped = true;
            lock.notifyAll();
        }
    }

    @Override
    public void run() {
        char[] code = filterCommands(source);
        emit("Program code size is " + code.length + " bytes.\n\n");

        int[] jump;
        try {
            jump = matchBrackets(code);
        } catch (IllegalArgumentException e) {
            listener.onFinished(e.getMessage());
            return;
        }

        byte[] cells = new byte[ARRAY_SIZE + 1];
        int pointer = 0;
        int ip = 0;

        while (ip < code.length) {
            if (stopped || paused) {
                if (!awaitRunnable()) {
                    listener.onFinished("Stopped");
                    return;
                }
            }

            switch (code[ip]) {
                case '>':
                    if (++pointer > ARRAY_SIZE) {
                        listener.onFinished("Error: data pointer moved past the end of the array");
                        return;
                    }
                    break;
                case '<':
                    if (--pointer < 0) {
                        listener.onFinished("Error: data pointer moved before the start of the array");
                        return;
                    }
                    break;
                case '+':
                    cells[pointer]++;
                    break;
                case '-':
                    cells[pointer]--;
                    break;
                case '.':
                    printByte(cells[pointer]);
                    break;
                case ',': {
                    listener.onWaitingForInput(true);
                    int value = readInput();
                    listener.onWaitingForInput(false);
                    if (value < 0) {
                        listener.onFinished("Stopped");
                        return;
                    }
                    cells[pointer] = (byte) value;
                    listener.onOutput((char) value);
                    break;
                }
                case '[':
                    if (cells[pointer] == 0) {
                        ip = jump[ip];
                    }
                    break;
                case ']':
                    if (cells[pointer] != 0) {
                        ip = jump[ip];
                    }
                    break;
                case '#':
                    if (debug) {
                        dump(pointer, ip, cells);
                        listener.onFinished("Debug stop");
                        return;
                    }
                    break;
                default:
                    break;
            }
            ip++;
        }

        listener.onFinished("Program finished.");
    }

    private static char[] filterCommands(String source) {
        StringBuilder sb = new StringBuilder(source.length());
        for (int i = 0; i < source.length(); i++) {
            char c = source.charAt(i);
            if (COMMANDS.indexOf(c) >= 0) {
                sb.append(c);
            }
        }
        return sb.toString().toCharArray();
    }

    private static int[] matchBrackets(char[] code) {
        int[] jump = new int[code.length];
        ArrayDeque<Integer> open = new ArrayDeque<>();
        for (int i = 0; i < code.length; i++) {
            if (code[i] == '[') {
                open.push(i);
            } else if (code[i] == ']') {
                if (open.isEmpty()) {
                    throw new IllegalArgumentException("Syntax error: unmatched ] at " + i);
                }
                int start = open.pop();
                jump[start] = i;
                jump[i] = start;
            }
        }
        if (!open.isEmpty()) {
            throw new IllegalArgumentException("Syntax error: unmatched [ at " + open.peek());
        }
        return jump;
    }

    private void printByte(byte value) {
        int b = value & 0xFF;
        if (b == 10) {
            listener.onOutput('\n');
        } else {
            listener.onOutput((char) b);
        }
    }

    private void emit(String text) {
        for (int i = 0; i < text.length(); i++) {
            listener.onOutput(text.charAt(i));
        }
    }

    private void dump(int pointer, int ip, byte[] cells) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("P=%5d   IP=%7d%n%n", pointer, ip));
        for (int i = 0; i <= 4; i++) {
            sb.append(String.format("A[%d]=%3d   ", i, cells[i] & 0xFF));
        }
        sb.append('\n');
        for (int i = 5; i <= 9; i++) {
            sb.append(String.format("A[%d]=%3d   ", i, cells[i] & 0xFF));
        }
        sb.append('\n');
        emit(sb.toString());
    }

    private boolean awaitRunnable() {
        synchronized (lock) {
            while (paused && !stopped) {
                waitOnLock();
            }
            return !stopped;
        }
    }

    private int readInput() {
        synchronized (lock) {
            while (input.isEmpty() && !stopped) {
                waitOnLock();
            }
            if (stopped || input.isEmpty()) {
                return -1;
            }
            return input.removeFirst();
        }
    }

    private void waitOnLock() {
        try {
            lock.wait();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            stopped = true;
        }
    }
}
