package com.bfdroid.app;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {

    private static final int REQUEST_LOAD = 1;
    private static final int REQUEST_SAVE = 2;
    private static final String DOWNLOADS_URI = "content://com.android.providers.downloads.documents/root/downloads";
    private static final String DEFAULT_FILE_NAME = "program.bf";
    private static final int MAX_SOURCE_BYTES = 8 * 1024 * 1024;

    private TextView fileNameView;
    private EditText sourceEdit;
    private CheckBox debugCheck;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        fileNameView = findViewById(R.id.fileNameView);
        sourceEdit = findViewById(R.id.sourceEdit);
        debugCheck = findViewById(R.id.debugCheck);
        Button loadButton = findViewById(R.id.loadButton);
        Button saveButton = findViewById(R.id.saveButton);
        Button clearButton = findViewById(R.id.clearButton);
        Button runButton = findViewById(R.id.runButton);
        Button quitButton = findViewById(R.id.quitButton);

        sourceEdit.setSaveEnabled(false);
        if (!Program.source.isEmpty()) {
            sourceEdit.setText(Program.source);
        }

        loadButton.setOnClickListener(v -> loadFile());
        saveButton.setOnClickListener(v -> saveFile());
        clearButton.setOnClickListener(v -> clearProgram());
        runButton.setOnClickListener(v -> runProgram());
        quitButton.setOnClickListener(v -> finish());
    }

    @Override
    protected void onStop() {
        Program.source = sourceEdit.getText().toString();
        super.onStop();
    }

    private void loadFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, Uri.parse(DOWNLOADS_URI));
        startActivityForResult(intent, REQUEST_LOAD);
    }

    private void saveFile() {
        String name = fileNameView.getText().toString();
        if (name.equals(getString(R.string.untitled))) {
            name = DEFAULT_FILE_NAME;
        }
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/octet-stream");
        intent.putExtra(Intent.EXTRA_TITLE, name);
        intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, Uri.parse(DOWNLOADS_URI));
        startActivityForResult(intent, REQUEST_SAVE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        if (requestCode == REQUEST_LOAD) {
            loadFile(data.getData());
        } else if (requestCode == REQUEST_SAVE) {
            writeFile(data.getData());
        }
    }

    private void loadFile(Uri uri) {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) {
                throw new IOException("no data stream");
            }
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int count;
            while ((count = in.read(chunk)) != -1) {
                if (buffer.size() + count > MAX_SOURCE_BYTES) {
                    throw new IOException("file is larger than 8 MB");
                }
                buffer.write(chunk, 0, count);
            }
            sourceEdit.setText(new String(buffer.toByteArray(), StandardCharsets.UTF_8));
            fileNameView.setText(displayName(uri));
        } catch (IOException e) {
            Toast.makeText(this, getString(R.string.load_failed, e.getMessage()), Toast.LENGTH_LONG).show();
        }
    }

    private void writeFile(Uri uri) {
        byte[] bytes = sourceEdit.getText().toString().getBytes(StandardCharsets.UTF_8);
        try (OutputStream out = getContentResolver().openOutputStream(uri, "wt")) {
            if (out == null) {
                throw new IOException("no output stream");
            }
            out.write(bytes);
            String name = displayName(uri);
            fileNameView.setText(name);
            Toast.makeText(this, getString(R.string.save_done, name), Toast.LENGTH_SHORT).show();
        } catch (IOException e) {
            Toast.makeText(this, getString(R.string.save_failed, e.getMessage()), Toast.LENGTH_LONG).show();
        }
    }

    private String displayName(Uri uri) {
        try (Cursor cursor = getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                return cursor.getString(0);
            }
        }
        return uri.getLastPathSegment();
    }

    private void clearProgram() {
        sourceEdit.setText("");
        fileNameView.setText(R.string.untitled);
        Program.source = "";
    }

    private void runProgram() {
        String code = sourceEdit.getText().toString();
        if (code.trim().isEmpty()) {
            Toast.makeText(this, R.string.empty_source, Toast.LENGTH_SHORT).show();
            return;
        }
        Program.source = code;
        Program.debug = debugCheck.isChecked();
        startActivity(new Intent(this, RunActivity.class));
    }
}
