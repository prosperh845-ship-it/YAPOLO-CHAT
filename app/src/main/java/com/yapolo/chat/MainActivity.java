
package com.yapolo.chat;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.FirebaseException;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.PhoneAuthCredential;
import com.google.firebase.auth.PhoneAuthOptions;
import com.google.firebase.auth.PhoneAuthProvider;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FieldValue;

import java.util.concurrent.TimeUnit;

public class MainActivity extends AppCompatActivity {

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private EditText phoneInput;
    private EditText codeInput;
    private EditText usernameInput;

    private TextView status;
    private ImageView photoView;

    private String verificationId;
    private String verifiedPhone;
    private Uri selectedPhotoUri;

    private LinearLayout layout;

    private static final int PICK_IMAGE = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FirebaseApp.initializeApp(this);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        FirebaseUser user = auth.getCurrentUser();

        if (user != null) {
            checkProfile();
        } else {
            showLogin();
        }
    }

    private void setupLayout() {
        ScrollView scroll = new ScrollView(this);

        layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(35, 45, 35, 35);
        layout.setGravity(Gravity.CENTER_HORIZONTAL);

        scroll.addView(layout);
        setContentView(scroll);
    }

    private TextView makeTitle(String text) {
        TextView title = new TextView(this);
        title.setText(text);
        title.setTextSize(27);
        title.setTextColor(Color.BLACK);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 20, 0, 30);
        layout.addView(title);
        return title;
    }

    private EditText makeInput(String hint) {
        EditText input = new EditText(this);
        input.setHint(hint);
        input.setTextSize(16);
        input.setPadding(20, 15, 20, 15);
        layout.addView(input);
        return input;
    }

    private Button makeButton(String text) {
        Button button = new Button(this);
        button.setText(text);
        layout.addView(button);
        return button;
    }

    private void makeStatus() {
        status = new TextView(this);
        status.setTextSize(15);
        status.setTextColor(Color.BLUE);
        status.setPadding(10, 20, 10, 20);
        layout.addView(status);
    }

    private void showLogin() {
        setupLayout();

        makeTitle("YAPOLO CHAT");

        TextView info = new TextView(this);
        info.setText("Injiza numero ya telefone yawe kugira winjire.");
        info.setTextSize(16);
        layout.addView(info);

        phoneInput = makeInput("Urugero: +257XXXXXXXX");

        Button continueButton = makeButton("CONTINUE");

        codeInput = makeInput("Injiza SMS verification code");

        Button verifyButton = makeButton("VERIFY");

        makeStatus();

        codeInput.setVisibility(View.GONE);
        verifyButton.setVisibility(View.GONE);

        continueButton.setOnClickListener(v -> {
            String phone = phoneInput.getText().toString().trim();

            if (phone.isEmpty() || !phone.startsWith("+")) {
                status.setText("Injiza numero yuzuye itangurwa na +257.");
                return;
            }

            verifiedPhone = phone;
            sendVerificationCode(phone, codeInput, verifyButton);
        });

        verifyButton.setOnClickListener(v -> {
            String code = codeInput.getText().toString().trim();

            if (verificationId == null || code.isEmpty()) {
                status.setText("Injiza code waronse kuri SMS.");
                return;
            }

            PhoneAuthCredential credential =
                    PhoneAuthProvider.getCredential(verificationId, code);

            signIn(credential);
        });
    }

    private void sendVerificationCode(
            String phone,
            EditText codeField,
            Button verifyButton) {

        status.setText("Turiko turarungika SMS...");

        PhoneAuthOptions options =
                PhoneAuthOptions.newBuilder(auth)
                        .setPhoneNumber(phone)
                        .setTimeout(60L, TimeUnit.SECONDS)
                        .setActivity(this)
                        .setCallbacks(
                                new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {

                                    @Override
                                    public void onVerificationCompleted(
                                            PhoneAuthCredential credential) {
                                        status.setText("Numero yemejwe. Turiko turinjira...");
                                        signIn(credential);
                                    }

                                    @Override
                                    public void onVerificationFailed(
                                            FirebaseException e) {
                                        status.setText(
                                                "VERIFICATION ERROR: " + e.getMessage());
                                    }

                                    @Override
                                    public void onCodeSent(
                                            String id,
                                            PhoneAuthProvider.ForceResendingToken token) {
                                        verificationId = id;

                                        codeField.setVisibility(View.VISIBLE);
                                        verifyButton.setVisibility(View.VISIBLE);

                                        status.setText(
                                                "SMS yarungitswe. Injiza code waronse.");
                                    }
                                })
                        .build();

        PhoneAuthProvider.verifyPhoneNumber(options);
    }

    private void signIn(PhoneAuthCredential credential) {
        status.setText("Turiko turagenzura code...");

        auth.signInWithCredential(credential)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        status.setText("Phone verified successfully!");
                        checkProfile();
                    } else {
                        String message = task.getException() == null
                                ? "Unknown error"
                                : task.getException().getMessage();

                        status.setText("LOGIN ERROR: " + message);
                    }
                });
    }

    private void checkProfile() {
        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {
            showLogin();
            return;
        }

        setupLayout();
        makeTitle("YAPOLO CHAT");
        makeStatus();

        status.setText("Turiko turarondera umwirondoro wawe...");

        db.collection("users")
                .document(user.getUid())
                .get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        showWelcome(
                                document.getString("username"));
                    } else {
                        showCreateProfile();
                    }
                })
                .addOnFailureListener(e -> {
                    status.setText(
                            "FIRESTORE ERROR: " + e.getMessage());

                    Button retry = makeButton("TRY AGAIN");
                    retry.setOnClickListener(v -> checkProfile());
                });
    }

    private void showCreateProfile() {
        setupLayout();

        makeTitle("CREATE YOUR PROFILE");

        TextView info = new TextView(this);
        info.setText("Hitamwo izina n'ifoto yawe.");
        info.setTextSize(16);
        layout.addView(info);

        usernameInput = makeInput("Username (3-20 characters)");

        photoView = new ImageView(this);
        LinearLayout.LayoutParams imageParams =
                new LinearLayout.LayoutParams(250, 250);
        imageParams.gravity = Gravity.CENTER;
        photoView.setLayoutParams(imageParams);
        photoView.setImageResource(
                android.R.drawable.ic_menu_camera);
        layout.addView(photoView);

        Button photoButton = makeButton("CHOOSE PROFILE PHOTO");

        makeStatus();

        photoButton.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.setType("image/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(intent, PICK_IMAGE);
        });

        Button saveButton = makeButton("SAVE PROFILE");

        saveButton.setOnClickListener(v -> saveProfile());
    }

    private void saveProfile() {
        String username =
                usernameInput.getText().toString().trim();

        if (!username.matches("[A-Za-z0-9_]{3,20}")) {
            status.setText(
                    "Username ibe hagati y'inyuguti 3 na 20. Koresha inyuguti, imibare canke _ gusa.");
            return;
        }

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {
            status.setText("Subira winjire muri application.");
            return;
        }

        status.setText("Turiko turabika umwirondoro...");

        java.util.Map<String, Object> profile =
                new java.util.HashMap<>();

        profile.put("uid", user.getUid());
        profile.put("username", username);
        profile.put("phoneNumber", user.getPhoneNumber());
        profile.put("createdAt", FieldValue.serverTimestamp());

        db.collection("users")
                .document(user.getUid())
                .set(profile)
                .addOnSuccessListener(unused -> {
                    showWelcome(username);
                })
                .addOnFailureListener(e -> {
                    status.setText(
                            "SAVE ERROR: " + e.getMessage());
                });
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_IMAGE
                && resultCode == Activity.RESULT_OK
                && data != null) {

            selectedPhotoUri = data.getData();

            if (selectedPhotoUri != null && photoView != null) {
                photoView.setImageURI(selectedPhotoUri);
            }
        }
    }

    private void showWelcome(String username) {
        setupLayout();

        makeTitle("YAPOLO CHAT");

        TextView welcome = new TextView(this);
        welcome.setText(
                "Welcome, " + (username == null ? "" : username) + "!");
        welcome.setTextSize(22);
        welcome.setGravity(Gravity.CENTER);
        welcome.setPadding(10, 30, 10, 30);
        layout.addView(welcome);

        TextView info = new TextView(this);
        info.setText("Umwirondoro wawe wabitswe muri Firebase.");
        info.setTextSize(16);
        layout.addView(info);

        Button logoutButton = makeButton("LOG OUT");

        logoutButton.setOnClickListener(v -> {
            auth.signOut();
            showLogin();
        });
    }
}
