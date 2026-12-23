package com.example.smsspoofing;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private EditText senderInput, bodyInput;
    private Button injectBtn;
    private TextView statusText;
    private final ExecutorService bg = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_main);

        senderInput = findViewById(R.id.senderInput);
        bodyInput = findViewById(R.id.bodyInput);
        injectBtn = findViewById(R.id.injectBtn);
        statusText = findViewById(R.id.statusText);

        injectBtn.setOnClickListener(v -> doInject());
    }

    private void doInject() {
        final String sender = senderInput.getText().toString().trim();
        final String body = bodyInput.getText().toString();
        if (TextUtils.isEmpty(sender)) {
            statusText.setText("Sender required");
            return;
        }
        injectBtn.setEnabled(false);
        statusText.setText("Running…");

        final android.content.Context appCtx = getApplicationContext();

        bg.execute(() -> {
            final int code;
            String msg;
            try {
                code = RootSmsInjector.injectWithCode(appCtx, sender, body);
                msg = "Exit code: " + code + " (" + describe(code) + ")";
            } catch (Throwable t) {
                msg = "Error: " + t;
            }
            final String out = msg;
            ui.post(() -> {
                statusText.setText(out);
                injectBtn.setEnabled(true);
            });
        });
    }

    private static String describe(int code) {
        switch (code) {
            case 0: return "SMS_RECEIVED broadcast OK";
            case 5: return "broadcasts failed";
            case 6: return "SMS_DELIVER OK, SMS_RECEIVED failed";
            case 4: return "unexpected failure";
            case 3: return "no broadcast method found";
            case 2: return "PDU creation failed";
            case 1: return "bad args";
            case -1: return "root or setup failure";
            default: return "unknown";
        }
    }
}