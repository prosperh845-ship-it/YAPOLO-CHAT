
package com.yapolo.chat;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FieldValue;

import java.util.HashMap;
import java.util.Map;

public class MainActivity extends Activity {

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private LinearLayout layout;
    private EditText emailInput, passwordInput;
    private EditText usernameInput, confirmInput;
    private TextView status;

    private static final int GREEN = Color.rgb(22, 132, 71);
    private static final int BLUE = Color.rgb(23, 105, 170);
    private static final int YELLOW = Color.rgb(242, 194, 48);
    private static final int BLACK = Color.rgb(23, 23, 23);
    private static final int WHITE = Color.WHITE;

    private boolean registerMode = false;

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

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    private void setupLayout() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(WHITE);

        layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER_HORIZONTAL);
        layout.setPadding(28, 35, 28, 35);

        scroll.addView(layout);
        setContentView(scroll);
    }

    private TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    private void makeHeader() {
        TextView logo = text("Y", 42, WHITE);
        logo.setGravity(Gravity.CENTER);
        logo.setTypeface(null, Typeface.BOLD);
        logo.setBackground(shape(GREEN, 100));

        LinearLayout.LayoutParams logoParams =
                new LinearLayout.LayoutParams(90, 90);
        logoParams.gravity = Gravity.CENTER;
        layout.addView(logo, logoParams);

        TextView title = text("YAPOLO CHAT", 29, BLACK);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 15, 0, 5);
        layout.addView(title);

        TextView subtitle = text(
                "Connect. Communicate. Share.",
                14, BLUE);
        subtitle.setGravity(Gravity.CENTER);
        layout.addView(subtitle);

        View line = new View(this);
        line.setBackgroundColor(YELLOW);

        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(75, 4);
        lp.gravity = Gravity.CENTER;
        lp.setMargins(0, 18, 0, 25);
        layout.addView(line, lp);
    }

    private EditText input(String hint, int type) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setTextSize(16);
        e.setSingleLine(true);
        e.setTextColor(BLACK);
        e.setHintTextColor(Color.GRAY);
        e.setInputType(type);
        e.setPadding(18, 13, 18, 13);
        e.setBackground(shape(
                Color.rgb(245, 247, 249), 18));

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(
                        -1, -2);
        p.setMargins(0, 8, 0, 8);
        layout.addView(e, p);

        return e;
    }

    private Button button(String label, int color) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(WHITE);
        b.setTextSize(15);
        b.setTypeface(null, Typeface.BOLD);
        b.setAllCaps(false);
        b.setBackground(shape(color, 20));

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(
                        -1, 55);
        p.setMargins(0, 12, 0, 8);
        layout.addView(b, p);

        return b;
    }

    private void makeStatus() {
        status = text("", 14, BLUE);
        status.setGravity(Gravity.CENTER);
        status.setPadding(5, 15, 5, 15);
        layout.addView(status);
    }

    private void showLogin() {
        registerMode = false;
        setupLayout();
        makeHeader();

        TextView heading = text("WELCOME BACK", 21, GREEN);
        heading.setTypeface(null, Typeface.BOLD);
        layout.addView(heading);

        TextView info = text(
                "Injira muri konti yawe ya YAPOLO CHAT.",
                15, BLACK);
        info.setPadding(0, 8, 0, 15);
        layout.addView(info);

        emailInput = input(
                "Email address",
                33);

        passwordInput = input(
                "Password",
                129);

        makeStatus();

        Button login = button("LOG IN", GREEN);

        TextView change = text(
                "Nta konti ufise? Iyandikishe hano.",
                15, BLUE);
        change.setGravity(Gravity.CENTER);
        change.setPadding(0, 20, 0, 15);
        layout.addView(change);

        change.setOnClickListener(v -> showRegister());

        login.setOnClickListener(v -> loginUser());

        TextView footer = text(
                "YAPOLO CHAT",
                12, BLACK);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, 30, 0, 10);
        layout.addView(footer);
    }

    private void showRegister() {
        registerMode = true;
        setupLayout();
        makeHeader();

        TextView heading = text("CREATE ACCOUNT", 21, GREEN);
        heading.setTypeface(null, Typeface.BOLD);
        layout.addView(heading);

        TextView info = text(
                "Fungura konti yawe ku buntu.",
                15, BLACK);
        info.setPadding(0, 8, 0, 15);
        layout.addView(info);

        usernameInput = input(
                "Username (3-20 characters)",
                1);

        emailInput = input(
                "Email address",
                33);

        passwordInput = input(
                "Password (at least 8 characters)",
                129);

        confirmInput = input(
                "Confirm password",
                129);

        makeStatus();

        Button register = button("CREATE ACCOUNT", GREEN);

        TextView change = text(
                "Usanzwe ufise konti? Injira hano.",
                15, BLUE);
        change.setGravity(Gravity.CENTER);
        change.setPadding(0, 20, 0, 15);
        layout.addView(change);

        change.setOnClickListener(v -> showLogin());

        register.setOnClickListener(v -> registerUser());
    }

    private void loginUser() {
        String email =
                emailInput.getText().toString().trim();

        String password =
                passwordInput.getText().toString();

        if (email.isEmpty() || password.isEmpty()) {
            status.setText("Injiza email na password.");
            return;
        }

        status.setText("Turiko turinjira...");

        auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        checkProfile();
                    } else {
                        status.setText(
                                "Ntivyashobotse kwinjira. Suzuma email na password.");
                    }
                });
    }

    private void registerUser() {
        String username =
                usernameInput.getText().toString().trim();

        String email =
                emailInput.getText().toString().trim();

        String password =
                passwordInput.getText().toString();

        String confirm =
                confirmInput.getText().toString();

        if (!username.matches("[A-Za-z0-9_]{3,20}")) {
            status.setText(
                    "Username ikwiye kugira inyuguti 3-20.");
            return;
        }

        if (email.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS
                .matcher(email).matches()) {
            status.setText("Injiza email ibereye.");
            return;
        }

        if (password.length() < 8) {
            status.setText(
                    "Password ikwiye kuba nibura inyuguti 8.");
            return;
        }

        if (!password.equals(confirm)) {
            status.setText("Password ntizihuye.");
            return;
        }

        status.setText("Turiko turafungura konti...");

        auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        saveProfile(username, email);
                    } else {
                        status.setText(
                                "REGISTER ERROR: " +
                                (task.getException() == null
                                ? "Error"
                                : task.getException().getMessage()));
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
        makeHeader();
        makeStatus();

        status.setText("Turiko turarondera konti yawe...");

        db.collection("users")
                .document(user.getUid())
                .get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        showWelcome(
                                document.getString("username"));
                    } else {
                        showRegisterProfile();
                    }
                })
                .addOnFailureListener(e -> {
                    status.setText(
                            "FIRESTORE ERROR: " + e.getMessage());

                    Button retry = button("TRY AGAIN", BLUE);
                    retry.setOnClickListener(v -> checkProfile());
                });
    }

    private void showRegisterProfile() {
        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {
            showLogin();
            return;
        }

        setupLayout();
        makeHeader();

        TextView heading = text("YOUR PROFILE", 21, GREEN);
        heading.setTypeface(null, Typeface.BOLD);
        layout.addView(heading);

        usernameInput = input(
                "Choose your username",
                1);

        makeStatus();

        Button save = button("SAVE PROFILE", GREEN);
        save.setOnClickListener(v -> {
            String username =
                    usernameInput.getText().toString().trim();

            if (!username.matches("[A-Za-z0-9_]{3,20}")) {
                status.setText(
                        "Username ibe hagati ya 3 na 20.");
                return;
            }

            saveProfile(username, user.getEmail());
        });
    }

    private void saveProfile(String username, String email) {
        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {
            showLogin();
            return;
        }

        status.setText("Turiko turabika profil...");

        Map<String, Object> profile = new HashMap<>();
        profile.put("uid", user.getUid());
        profile.put("username", username);
        profile.put("email", email);
        profile.put("createdAt", FieldValue.serverTimestamp());

        db.collection("users")
                .document(user.getUid())
                .set(profile)
                .addOnSuccessListener(unused ->
                        showWelcome(username))
                .addOnFailureListener(e ->
                        status.setText(
                                "SAVE ERROR: " + e.getMessage()));
    }

    private void showWelcome(String username) {
        setupLayout();
        makeHeader();

        TextView welcome = text(
                "WELCOME, " +
                (username == null ? "" : username),
                22, GREEN);
        welcome.setTypeface(null, Typeface.BOLD);
        welcome.setGravity(Gravity.CENTER);
        welcome.setPadding(0, 25, 0, 20);
        layout.addView(welcome);

        TextView info = text(
                "Konti yawe ya YAPOLO CHAT irakora.",
                15, BLACK);
        info.setGravity(Gravity.CENTER);
        layout.addView(info);

        Button sim = button("YAPOLO SIM", GREEN);
        Button net = button("YAPOLO NET", BLUE);

        sim.setOnClickListener(v ->
                Toast.makeText(this,
                        "YAPOLO SIM: Turiko turayitegura.",
                        Toast.LENGTH_LONG).show());

        net.setOnClickListener(v ->
                Toast.makeText(this,
                        "YAPOLO NET: Turiko turayitegura.",
                        Toast.LENGTH_LONG).show());

        Button logout = button("LOG OUT", BLACK);
        logout.setOnClickListener(v -> {
            auth.signOut();
            showLogin();
        });
    }
}
