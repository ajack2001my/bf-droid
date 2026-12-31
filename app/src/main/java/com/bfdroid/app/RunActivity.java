package com.bfdroid.app;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;

public class RunActivity extends Activity implements BrainfuckInterpreter.Listener {

    private static final int MAX_SHOWN_CHARS = 20000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable flushRunnable = this::flushOutput;
    private final StringBuilder pending = new StringBuilder();
    private final StringBuilder shown = new StringBuilder();
    private boolean flushScheduled;
    private boolean finished;

    private BrainfuckInterpreter interpreter;
    private Button keyboardButton;
    private Button pauseButton;
    private Button quitButton;
    private ScrollView outputScroll;
    private TextView outputView;
    private EditText inputField;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_run);

        keyboardButton = findViewById(R.id.keyboardButton);
        pauseButton = findViewById(R.id.pauseButton);
        quitButton = findViewById(R.id.quitButton);
        outputScroll = findViewById(R.id.outputScroll);
        outputView = findViewById(R.id.outputView);
        inputField = findViewById(R.id.inputField);

        keyboardButton.setOnClickListener(v -> toggleKeyboard());
        pauseButton.setOnClickListener(v -> togglePause());
        quitButton.setOnClickListener(v -> finish());
        inputField.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND || actionId == EditorInfo.IME_ACTION_DONE) {
                interpreter.addInput('\n');
                return true;
            }
            return false;
        });

        interpreter = new BrainfuckInterpreter(Program.source, Program.debug, this);
        inputField.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (s.length() == 0) {
                    return;
                }
                for (int i = 0; i < s.length(); i++) {
                    interpreter.addInput(s.charAt(i));
                }
                s.clear();
            }
        });
        new Thread(interpreter, "brainfuck").start();
    }

    @Override
    protected void onDestroy() {
        if (isFinishing() && interpreter != null) {
            interpreter.stop();
        }
        super.onDestroy();
    }

    private void toggleKeyboard() {
        if (inputField.getVisibility() == View.VISIBLE) {
            hideInput();
        } else {
            showInput();
        }
    }

    private void showInput() {
        if (finished) {
            return;
        }
        inputField.setVisibility(View.VISIBLE);
        inputField.post(() -> {
            inputField.requestFocus();
            InputMethodManager imm = getSystemService(InputMethodManager.class);
            imm.showSoftInput(inputField, InputMethodManager.SHOW_IMPLICIT);
        });
    }

    private void hideInput() {
        InputMethodManager imm = getSystemService(InputMethodManager.class);
        imm.hideSoftInputFromWindow(inputField.getWindowToken(), 0);
        inputField.setVisibility(View.GONE);
    }

    private void togglePause() {
        boolean nowPaused = !interpreter.isPaused();
        interpreter.setPaused(nowPaused);
        pauseButton.setText(nowPaused ? R.string.resume : R.string.pause);
    }

    @Override
    public void onOutput(char c) {
        appendOutput(String.valueOf(c));
    }

    @Override
    public void onWaitingForInput(boolean waiting) {
        handler.post(() -> {
            if (waiting) {
                showInput();
            }
        });
    }

    @Override
    public void onFinished(String message) {
        appendOutput("\n[" + message + "]\n");
        handler.post(() -> {
            finished = true;
            pauseButton.setEnabled(false);
            keyboardButton.setEnabled(false);
            hideInput();
        });
    }

    private void appendOutput(String text) {
        synchronized (pending) {
            pending.append(text);
            if (flushScheduled) {
                return;
            }
            flushScheduled = true;
        }
        handler.post(flushRunnable);
    }

    private void flushOutput() {
        String text;
        synchronized (pending) {
            text = pending.toString();
            pending.setLength(0);
            flushScheduled = false;
        }
        shown.append(text);
        if (shown.length() > MAX_SHOWN_CHARS) {
            shown.delete(0, shown.length() - MAX_SHOWN_CHARS);
        }
        outputView.setText(shown.toString());
        outputScroll.post(() -> outputScroll.fullScroll(View.FOCUS_DOWN));
    }
}
