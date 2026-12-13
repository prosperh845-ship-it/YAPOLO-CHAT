
package com.yapolo.chat;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.FirebaseException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.PhoneAuthCredential;
import com.google.firebase.auth.PhoneAuthOptions;
import com.google.firebase.auth.PhoneAuthProvider;

import java.util.concurrent.TimeUnit;

public class MainActivity extends Activity {

    private FirebaseAuth auth;
    private EditText phoneInput;
    private EditText codeInput;
    private TextView status;
    private Button sendButton;
    private Button verifyButton;
    private String verificationId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            auth = FirebaseAuth.getInstance();

            LinearLayout layout = new LinearLayout(this);
            layout.setOrientation(LinearLayout.VERTICAL);
            layout.setGravity(Gravity.CENTER);
            layout.setPadding(28, 30, 28, 30);
            layout.setBackgroundColor(Color.WHITE);

            TextView logo = new TextView(this);
            logo.setText("YAPOLO CHAT");
            logo.setTextSize(30);
            logo.setTypeface(null, Typeface.BOLD);
            logo.setTextColor(Color.rgb(22, 163, 74));
            logo.setGravity(Gravity.CENTER);

            TextView welcome = new TextView(this);
            welcome.setText("Welcome to YAPOLO CHAT");
            welcome.setTextSize(21);
            welcome.setTextColor(Color.BLACK);
            welcome.setGravity(Gravity.CENTER);
            welcome.setPadding(0, 30, 0, 10);

            TextView instruction = new TextView(this);
            instruction.setText("Enter your phone number to continue");
            instruction.setTextSize(15);
            instruction.setTextColor(Color.DKGRAY);
            instruction.setGravity(Gravity.CENTER);
            instruction.setPadding(0, 5, 0, 20);

            phoneInput = new EditText(this);
            phoneInput.setHint("+257XXXXXXXX");
            phoneInput.setInputType(InputType.TYPE_CLASS_PHONE);
            phoneInput.setSingleLine(true);
            phoneInput.setTextSize(17);

            sendButton = new Button(this);
            sendButton.setText("CONTINUE");

            codeInput = new EditText(this);
            codeInput.setHint("Enter verification code");
            codeInput.setInputType(InputType.TYPE_CLASS_NUMBER);
            codeInput.setSingleLine(true);
            codeInput.setVisibility(View.GONE);

            verifyButton = new Button(this);
            verifyButton.setText("VERIFY CODE");
            verifyButton.setVisibility(View.GONE);

            status = new TextView(this);
            status.setText("");
            status.setTextColor(Color.DKGRAY);
            status.setTextSize(14);
            status.setGravity(Gravity.CENTER);
            status.setPadding(0, 15, 0, 0);

            TextView notice = new TextView(this);
            notice.setText("Your phone number is used for account verification.");
            notice.setTextColor(Color.GRAY);
            notice.setTextSize(12);
            notice.setGravity(Gravity.CENTER);
            notice.setPadding(0, 20, 0, 0);

            layout.addView(logo);
            layout.addView(welcome);
            layout.addView(instruction);
            layout.addView(phoneInput);
            layout.addView(sendButton);
            layout.addView(codeInput);
            layout.addView(verifyButton);
            layout.addView(status);
            layout.addView(notice);

            setContentView(layout);

            sendButton.setOnClickListener(v -> sendVerificationCode());
            verifyButton.setOnClickListener(v -> verifyCode());

        } catch (Exception e) {
            Toast.makeText(this,
                "Startup error: " + e.getMessage(),
                Toast.LENGTH_LONG).show();
        }
    }

    private void sendVerificationCode() {
        try {
            String phone = phoneInput.getText().toString().trim();
            phone = phone.replace(" ", "").replace("-", "");

            if (phone.isEmpty()) {
                phoneInput.setError("Enter phone number");
                return;
            }

            if (!phone.startsWith("+")) {
                phone = "+257" + phone;
            }

            final String finalPhone = phone;

            sendButton.setEnabled(false);
            status.setText("Connecting to Firebase...");

            PhoneAuthOptions options =
                PhoneAuthOptions.newBuilder(auth)
                    .setPhoneNumber(finalPhone)
                    .setTimeout(60L, TimeUnit.SECONDS)
                    .setActivity(this)
                    .setCallbacks(
                        new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {

                            @Override
                            public void onVerificationCompleted(
                                PhoneAuthCredential credential) {
                                signIn(credential);
                            }

                            @Override
                            public void onVerificationFailed(
                                FirebaseException e) {
                                sendButton.setEnabled(true);
                                status.setText(
                                    "Firebase error: " + e.getMessage());
                            }

                            @Override
                            public void onCodeSent(
                                String id,
                                PhoneAuthProvider.ForceResendingToken token) {
                                verificationId = id;
                                codeInput.setVisibility(View.VISIBLE);
                                verifyButton.setVisibility(View.VISIBLE);
                                sendButton.setEnabled(true);
                                status.setText(
                                    "Enter your test verification code.");
                            }

                            @Override
                            public void onCodeAutoRetrievalTimeOut(String id) {
                                status.setText(
                                    "Enter verification code manually.");
                            }
                        })
                    .build();

            PhoneAuthProvider.verifyPhoneNumber(options);

        } catch (Exception e) {
            sendButton.setEnabled(true);
            status.setText("Error: " + e.getMessage());
        }
    }

    private void verifyCode() {
        try {
            String code = codeInput.getText().toString().trim();

            if (verificationId == null) {
                status.setText("Request a code first.");
                return;
            }

            if (code.isEmpty()) {
                codeInput.setError("Enter verification code");
                return;
            }

            PhoneAuthCredential credential =
                PhoneAuthProvider.getCredential(verificationId, code);

            signIn(credential);

        } catch (Exception e) {
            status.setText("Code error: " + e.getMessage());
        }
    }

    private void signIn(PhoneAuthCredential credential) {
        status.setText("Checking verification code...");

        auth.signInWithCredential(credential)
            .addOnCompleteListener(this, task -> {
                if (task.isSuccessful()) {
                    status.setText("Phone verified successfully!");
                    Toast.makeText(this,
                        "Welcome to YAPOLO CHAT!",
                        Toast.LENGTH_LONG).show();
                } else {
                    String message = task.getException() != null
                        ? task.getException().getMessage()
                        : "Verification failed";

                    status.setText(message);
                }
            });
    }
}
