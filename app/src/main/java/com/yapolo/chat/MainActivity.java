
package com.yapolo.chat;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.text.InputType;
import android.content.Intent;
import android.net.Uri;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.*;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class MainActivity extends Activity {

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private EditText phoneInput, codeInput, usernameInput;
    private TextView status;
    private Button sendButton, verifyButton, saveButton, photoButton;
    private ImageView profileImage;

    private String verificationId;
    private Uri selectedPhotoUri;

    private LinearLayout layout;

    private int green = Color.rgb(22, 163, 74);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            FirebaseApp.initializeApp(this);
            auth = FirebaseAuth.getInstance();
            db = FirebaseFirestore.getInstance();

            if (auth.getCurrentUser() != null) {
                checkProfile();
            } else {
                showLoginScreen();
            }

        } catch (Exception e) {
            Toast.makeText(this, "Startup error: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void setupLayout() {
        layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(28, 30, 28, 30);
        layout.setBackgroundColor(Color.WHITE);
    }

    private TextView makeText(String value, int size, int color) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setGravity(Gravity.CENTER);
        return text;
    }

    private void showLoginScreen() {

        setupLayout();

        TextView logo = makeText("YAPOLO CHAT", 30, green);
        TextView welcome = makeText("Welcome to YAPOLO CHAT", 21,
                Color.BLACK);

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

        status = makeText("", 14, Color.DKGRAY);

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
    }

    private void sendVerificationCode() {

        String phone = phoneInput.getText().toString().trim()
                .replace(" ", "").replace("-", "");

        if (phone.isEmpty()) {
            phoneInput.setError("Enter phone number");
            return;
        }

        if (!phone.startsWith("+")) {
            phone = "+257" + phone;
        }

        sendButton.setEnabled(false);
        status.setText("Connecting to Firebase...");

        PhoneAuthOptions options = PhoneAuthOptions.newBuilder(auth)
                .setPhoneNumber(phone)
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
                    public void onVerificationFailed(FirebaseException e) {
                        sendButton.setEnabled(true);
                        status.setText("Verification error: " +
                                e.getMessage());
                    }

                    @Override
                    public void onCodeSent(
                            String id,
                            PhoneAuthProvider.ForceResendingToken token) {

                        verificationId = id;
                        codeInput.setVisibility(View.VISIBLE);
                        verifyButton.setVisibility(View.VISIBLE);
                        sendButton.setEnabled(true);
                        status.setText("Enter your verification code.");
                    }

                    @Override
                    public void onCodeAutoRetrievalTimeOut(String id) {
                        status.setText("Enter code manually.");
                    }
                }).build();

        PhoneAuthProvider.verifyPhoneNumber(options);
    }

    private void verifyCode() {

        String code = codeInput.getText().toString().trim();

        if (verificationId == null || code.isEmpty()) {
            status.setText("Request a code first.");
            return;
        }

        PhoneAuthCredential credential =
                PhoneAuthProvider.getCredential(verificationId, code);

        signIn(credential);
    }

    private void signIn(PhoneAuthCredential credential) {

        auth.signInWithCredential(credential)
                .addOnCompleteListener(this, task -> {

                    if (task.isSuccessful()) {
                        checkProfile();
                    } else {
                        status.setText("Sign-in error: " +
                                task.getException().getMessage());
                    }
                });
    }

    private void checkProfile() {

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {
            showLoginScreen();
            return;
        }

        status = makeText("Checking profile...", 16, Color.DKGRAY);
        setupLayout();
        layout.addView(status);
        setContentView(layout);

        db.collection("users")
                .document(user.getUid())
                .get()
                .addOnSuccessListener(document -> {

                    if (document.exists()) {
                        String username = document.getString("username");
                        showWelcomeScreen(username);
                    } else {
                        showCreateProfile();
                    }
                })
                .addOnFailureListener(e -> {

                    Toast.makeText(this,
                            "Database error: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();

                    showCreateProfile();
                });
    }

    private void showCreateProfile() {

        setupLayout();

        TextView title = makeText("CREATE PROFILE", 26, green);
        TextView description = makeText(
                "Choose your username and profile photo",
                16, Color.DKGRAY);

        profileImage = new ImageView(this);
        profileImage.setImageResource(
                android.R.drawable.ic_menu_camera);
        profileImage.setScaleType(ImageView.ScaleType.CENTER_CROP);

        LinearLayout.LayoutParams imageParams =
                new LinearLayout.LayoutParams(180, 180);
        imageParams.gravity = Gravity.CENTER;
        imageParams.setMargins(0, 20, 0, 20);

        profileImage.setLayoutParams(imageParams);

        photoButton = new Button(this);
        photoButton.setText("CHOOSE PROFILE PHOTO");

        usernameInput = new EditText(this);
        usernameInput.setHint("Choose your username");
        usernameInput.setSingleLine(true);

        usernameInput.setInputType(
                InputType.TYPE_CLASS_TEXT |
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);

        saveButton = new Button(this);
        saveButton.setText("SAVE PROFILE");

        status = makeText("", 14, Color.DKGRAY);

        layout.addView(title);
        layout.addView(description);
        layout.addView(profileImage);
        layout.addView(photoButton);
        layout.addView(usernameInput);
        layout.addView(saveButton);
        layout.addView(status);

        setContentView(layout);

        photoButton.setOnClickListener(v -> choosePhoto());

        saveButton.setOnClickListener(v -> saveProfile());
    }

    private void choosePhoto() {

        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("image/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION |
                Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);

        startActivityForResult(intent, 100);
    }

    @Override
    protected void onActivityResult(
            int requestCode, int resultCode, Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == 100 && resultCode == RESULT_OK
                && data != null) {

            selectedPhotoUri = data.getData();

            if (selectedPhotoUri != null) {
                try {
                    getContentResolver().takePersistableUriPermission(
                            selectedPhotoUri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (Exception ignored) { }

                profileImage.setImageURI(selectedPhotoUri);
            }
        }
    }

    private void saveProfile() {

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {
            showLoginScreen();
            return;
        }

        String username = usernameInput.getText().toString().trim();

        if (!username.matches("[A-Za-z0-9_]{3,20}")) {
            usernameInput.setError(
                    "Use 3-20 letters, numbers or underscore");
            return;
        }

        saveButton.setEnabled(false);
        status.setText("Saving your profile...");

        Map<String, Object> profile = new HashMap<>();

        profile.put("uid", user.getUid());
        profile.put("username", username);
        profile.put("phoneNumber", user.getPhoneNumber());
        profile.put("createdAt",
                com.google.firebase.firestore.FieldValue.serverTimestamp());

        db.collection("users")
                .document(user.getUid())
                .set(profile)
                .addOnSuccessListener(unused -> {
                    showWelcomeScreen(username);
                })
                .addOnFailureListener(e -> {
                    saveButton.setEnabled(true);
                    status.setText("Save error: " + e.getMessage());
                });
    }

    private void showWelcomeScreen(String username) {

        setupLayout();

        TextView logo = makeText("YAPOLO CHAT", 30, green);

        TextView welcome = makeText(
                "Welcome, " + username + "!",
                23, Color.BLACK);

        TextView message = makeText(
                "Your profile is ready.",
                17, Color.DKGRAY);

        Button logoutButton = new Button(this);
        logoutButton.setText("LOG OUT");

        layout.addView(logo);
        layout.addView(welcome);
        layout.addView(message);
        layout.addView(logoutButton);

        setContentView(layout);

        logoutButton.setOnClickListener(v -> {
            auth.signOut();
            showLoginScreen();
        });
    }
}
