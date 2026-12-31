# BF Droid

An Android app that loads, edits, and runs Brainfuck (`.bf`) programs. The interpreter follows `bf.pas`, the Free Pascal version included in this folder.

(c) Copyright Adrian Chiang, 2026. All Rights Reserved.

## Features

- **Splash screen** with the app icon, name, credits, and copyright, shown for about 2.5 seconds. The credits say BF Droid is based on `bf.pas` from https://github.com/ajack2001my/brainfuck and Urban Mueller's original Brainfuck documentation.
- **Editor**: type or paste code, or use the row of buttons at the top:
  - **Load**: opens a `.bf` file (the file picker starts in Downloads).
  - **Save**: writes the code in the editor to a `.bf` file you choose (the picker starts in Downloads and suggests the current file name, or `program.bf`).
  - **Clear**: erases the code and file name from memory.
  - **Run**: runs the program.
  - **Quit**: closes the app.
  
  The file name is shown above the editor.
- **Debug mode** checkbox: enables the `#` command, which stops the program and shows the pointer and cells 0-9, as with `-debug` in `bf.pas`.
- **Run screen** with three buttons:
  - **Keyboard**: shows or hides the input box and the on-screen keyboard. The box also opens when the program reaches a `,` command.
  - **Pause** / **Resume**: pauses or resumes the program.
  - **Quit**: stops the program and returns to the editor.
- **Input**: each key typed is sent to the program's `,` command as it is typed. Enter sends a newline.

## Interpreter (from `bf.pas`)

- Only the nine command characters `< > + - . , [ ] #` are kept; all other characters are comments.
- Brackets are matched before the run. Unmatched brackets give the same syntax errors as `bf.pas`.
- Cells are bytes that wrap around (0-255). The array has 30,000 cells.
- Output of 10 is shown as a newline.
- The `#` command only works in debug mode.

## Limits

- The output box shows only the last 20,000 characters.
- The whole file is loaded into the editor, so very large files can be slow to open. A 4 MB file runs. Files over 8 MB are refused, matching the code size limit in `bf.pas`.
- Android backup is off, so app data is not backed up.
- Going past either end of the 30,000-cell array stops the program with an error.

## Requirements

- Android 8.0 (API 26) or later.
- Android SDK 36 and JDK 17 to build.

## Build and install

```
gradlew.bat assembleDebug
```

The APK is written to `app\build\outputs\apk\debug\app-debug.apk`.

## Project structure

```
app\src\main\java\com\bfdroid\app\
  SplashActivity.java        Startup screen, opens MainActivity
  MainActivity.java          Editor: open, type, debug option, Run
  RunActivity.java           Run screen: output, input, Keyboard, Pause, Quit
  BrainfuckInterpreter.java  Interpreter ported from bf.pas
  Program.java               Passes the source and debug flag to RunActivity
app\src\main\res\            Layouts, strings, theme, launcher icons
bf.pas                       Reference Pascal interpreter
icon.png                     Source image for the launcher icon (512x512)
```

## Version

1.0 (`versionName` in `app/build.gradle`).
