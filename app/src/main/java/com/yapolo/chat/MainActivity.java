
package com.yapolo.chat;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.text.InputType;
import android.content.Context;
import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.io.StringWriter;

import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseException;
import com.google.firebase.auth.*;

import java.util.concurrent.TimeUnit;

public class MainActivity extends Activity {

    private FirebaseAuth auth;
    private EditText phoneInput, codeInput;
    private TextView status;
    private Button sendButton, verifyButton;
    private String verificationId;

    private void saveLog(String message) {
        try {
            File file = new File(getFilesDir(), "yapolo_crash_log.txt");
            FileWriter writer = new FileWriter(file, true);
            writer.write("\n\n" + message);
            writer.close();
        } catch (Exception ignored) { }
    }

    private void showError(String title, Throwable error) {
        StringWriter sw = new StringWriter();
        error.printStackTrace(new PrintWriter(sw));
        saveLog(title + "\n" + sw);
        if (status != null) status.setText(title + ": " + error.getMessage());
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            showError("CRASH", error);
            android.os.Process.killProcess(android.os.Process.myPid());
        });

        try {
            FirebaseApp.initializeApp(this);
            auth = FirebaseAuth.getInstance();

            LinearLayout layout = new LinearLayout(this);
            layout.setOrientation(LinearLayout.VERTICAL);
            layout.setGravity(Gravity.CENTER);
            layout.setPadding(28, 30, 28, 30);
            layout.setBackgroundColor(Color.WHITE);

            TextView logo = new TextView(this);
            logo.setText("YAPOLO CHAT");
            logo.setTextSize(30);
            logo.setTextColor(Color.rgb(22, 163, 74));
            logo.setGravity(Gravity.CENTER);

            TextView welcome = new TextView(this);
            welcome.setText("Welcome to YAPOLO CHAT");
            welcome.setTextSize(21);
            welcome.setTextColor(Color.BLACK);
            welcome.setGravity(Gravity.CENTER);

            phoneInput = new EditText(this);
            phoneInput.setHint("+257XXXXXXXX");
            phoneInput.setInputType(InputType.TYPE_CLASS_PHONE);

            sendButton = new Button(this);
            sendButton.setText("CONTINUE");

            codeInput = new EditText(this);
            codeInput.setHint("Verification code");
            codeInput.setInputType(InputType.TYPE_CLASS_NUMBER);
            codeInput.setVisibility(View.GONE);

            verifyButton = new Button(this);
            verifyButton.setText("VERIFY CODE");
            verifyButton.setVisibility(View.GONE);

            status = new TextView(this);
            status.setTextColor(Color.DKGRAY);
            status.setGravity(Gravity.CENTER);

            layout.addView(logo);
            layout.addView(welcome);
            layout.addView(phoneInput);
            layout.addView(sendButton);
            layout.addView(codeInput);
            layout.addView(verifyButton);
            layout.addView(status);

            setContentView(layout);

            sendButton.setOnClickListener(v -> sendVerificationCode());
            verifyButton.setOnClickListener(v -> verifyCode());

        } catch (Throwable e) {
            saveLog("STARTUP ERROR: " + e);
            Toast.makeText(this, "Startup error: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void sendVerificationCode() {
        try {
            String phone = phoneInput.getText().toString().trim()
                    .replace(" ", "").replace("-", "");

            if (phone.isEmpty()) {
                phoneInput.setError("Enter phone number");
                return;
            }

            if (!phone.startsWith("+")) phone = "+257" + phone;

            sendButton.setEnabled(false);
            status.setText("Connecting to Firebase...");

            PhoneAuthOptions options = PhoneAuthOptions.newBuilder(auth)
                    .setPhoneNumber(phone)
                    .setTimeout(60L, TimeUnit.SECONDS)
                    .setActivity(this)
                    .setCallbacks(new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {

                        @Override
                        public void onVerificationCompleted(PhoneAuthCredential credential) {
                            signIn(credential);
                        }

                        @Override
                        public void onVerificationFailed(FirebaseException e) {
                            sendButton.setEnabled(true);
                            showError("FIREBASE VERIFICATION ERROR", e);
                        }

                        @Override
                        public void onCodeSent(String id,
                                PhoneAuthProvider.ForceResendingToken token) {
                            verificationId = id;
                            codeInput.setVisibility(View.VISIBLE);
                            verifyButton.setVisibility(View.VISIBLE);
                            sendButton.setEnabled(true);
                            status.setText("Enter your test verification code.");
                        }

                        @Override
                        public void onCodeAutoRetrievalTimeOut(String id) {
                            status.setText("Enter code manually.");
                        }
                    }).build();

            PhoneAuthProvider.verifyPhoneNumber(options);

        } catch (Throwable e) {
            sendButton.setEnabled(true);
            showError("SEND CODE ERROR", e);
        }
    }

    private void verifyCode() {
        try {
            String code = codeInput.getText().toString().trim();

            if (verificationId == null || code.isEmpty()) {
                status.setText("Request a code first and enter it.");
                return;
            }

            PhoneAuthCredential credential =
                    PhoneAuthProvider.getCredential(verificationId, code);
            signIn(credential);

        } catch (Throwable e) {
            showError("VERIFY ERROR", e);
        }
    }

    private void signIn(PhoneAuthCredential credential) {
        try {
            auth.signInWithCredential(credential)
                    .addOnCompleteListener(this, task -> {
                        if (task.isSuccessful()) {
                            status.setText("Phone verified successfully!");
                        } else {
                            showError("SIGN-IN ERROR", task.getException());
                        }
                    });
        } catch (Throwable e) {
            showError("SIGN-IN CRASH", e);
        }
    }
}
