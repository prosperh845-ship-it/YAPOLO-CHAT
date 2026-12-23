
package com.yapolo.chat;

import android.app.Activity;
import android.app.role.RoleManager;
import android.os.Bundle;
import android.os.Build;
import android.content.Intent;
import android.provider.Telephony;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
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

    private static final int REQUEST_SMS_ROLE = 501;

    public static final String EXTRA_OPEN_NET =
            "com.yapolo.chat.OPEN_NET";

    private boolean roleRequestStarted = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(GREEN);
        getWindow().setNavigationBarColor(BLACK);

        FirebaseApp.initializeApp(this);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        if (getIntent().getBooleanExtra(EXTRA_OPEN_NET, false)) {
            openNet();
        } else {
            openSmsSection();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);

        setIntent(intent);

        if (intent.getBooleanExtra(EXTRA_OPEN_NET, false)) {
            openNet();
        }
    }

    @Override
    public void onBackPressed() {
        returnToSms();
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    private void setupLayout() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(WHITE);

        layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER_HORIZONTAL);
        layout.setPadding(22, 25, 22, 25);

        scroll.addView(layout);
        setContentView(scroll);
    }

    private TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(true);
        return t;
    }

    private void makeHeader() {
        TextView logo = text("Y", 42, WHITE);
        logo.setTypeface(null, Typeface.BOLD);
        logo.setBackground(shape(GREEN, 100));

        LinearLayout.LayoutParams logoParams =
                new LinearLayout.LayoutParams(85, 85);
        logoParams.gravity = Gravity.CENTER;
        layout.addView(logo, logoParams);

        TextView title = text("YAPOLO CHAT", 29, BLACK);
        title.setTypeface(null, Typeface.BOLD);
        title.setPadding(0, 12, 0, 5);
        layout.addView(title);

        TextView subtitle = text(
                "Connecter. Communiquer. Partager.",
                15, BLUE);
        layout.addView(subtitle);

        android.view.View line = new android.view.View(this);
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
                new LinearLayout.LayoutParams(-1, -2);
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
        b.setGravity(Gravity.CENTER);
        b.setIncludeFontPadding(true);
        b.setPadding(12, 8, 12, 8);
        b.setMinHeight(58);
        b.setBackground(shape(color, 20));

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, 58);
        p.setMargins(0, 10, 0, 8);
        layout.addView(b, p);

        return b;
    }

    private void makeStatus() {
        status = text("", 14, BLUE);
        status.setPadding(5, 15, 5, 15);
        layout.addView(status);
    }

    // =====================================
    // OUVRIR SMS DIRECTEMENT
    // =====================================

    private void openSmsSection() {

        String defaultSms =
                Telephony.Sms.getDefaultSmsPackage(this);

        if (getPackageName().equals(defaultSms)) {
            launchSmsActivity();
            return;
        }

        requestSmsRole();
    }

    private void requestSmsRole() {

        if (roleRequestStarted) {
            return;
        }

        roleRequestStarted = true;

        try {

            if (Build.VERSION.SDK_INT >= 29) {

                RoleManager roleManager =
                        getSystemService(RoleManager.class);

                if (roleManager != null &&
                        roleManager.isRoleAvailable(
                                RoleManager.ROLE_SMS)) {

                    if (!roleManager.isRoleHeld(
                            RoleManager.ROLE_SMS)) {

                        startActivityForResult(
                                roleManager.createRequestRoleIntent(
                                        RoleManager.ROLE_SMS),
                                REQUEST_SMS_ROLE);

                    } else {
                        launchSmsActivity();
                    }

                } else {
                    roleRequestStarted = false;
                    showRoleError();
                }

            } else {

                Intent intent = new Intent(
                        Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT);

                intent.putExtra(
                        Telephony.Sms.Intents.EXTRA_PACKAGE_NAME,
                        getPackageName());

                startActivityForResult(
                        intent, REQUEST_SMS_ROLE);
            }

        } catch (Exception e) {

            roleRequestStarted = false;
            showRoleError();
        }
    }

    private void showRoleError() {
        Toast.makeText(
                this,
                "Impossible de demander le rôle SMS.",
                Toast.LENGTH_LONG
        ).show();
    }

    private void launchSmsActivity() {

        roleRequestStarted = false;

        Intent intent = new Intent(
                MainActivity.this,
                SmsActivity.class);

        startActivity(intent);
        finish();
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data) {

        super.onActivityResult(
                requestCode, resultCode, data);

        if (requestCode == REQUEST_SMS_ROLE) {

            roleRequestStarted = false;

            String defaultSms =
                    Telephony.Sms.getDefaultSmsPackage(this);

            if (getPackageName().equals(defaultSms)) {

                launchSmsActivity();

            } else {

                Toast.makeText(
                        this,
                        "YAPOLO CHAT n'est pas l'application SMS par défaut.",
                        Toast.LENGTH_LONG
                ).show();
            }
        }
    }

    // =====================================
    // RETOUR AUX DISCUSSIONS SMS
    // =====================================

    private void returnToSms() {

        if (!isTaskRoot()) {
            finish();
            return;
        }

        openSmsSection();
    }

    // =====================================
    // YAPOLO NET
    // =====================================

    private void openNet() {

        if (auth.getCurrentUser() == null) {
            showLogin();
        } else {
            checkProfile();
        }
    }

    private void showLogin() {

        setupLayout();
        makeHeader();

        TextView heading = text(
                "CONNEXION", 21, GREEN);
        heading.setTypeface(null, Typeface.BOLD);
        layout.addView(heading);

        TextView info = text(
                "Connectez-vous à votre compte YAPOLO NET.",
                15, BLACK);
        info.setPadding(0, 8, 0, 15);
        layout.addView(info);

        emailInput = input("Adresse e-mail", 33);
        passwordInput = input("Mot de passe", 129);

        makeStatus();

        Button login = button("SE CONNECTER", GREEN);
        Button register = button("CRÉER UN COMPTE", BLUE);
        Button back = button("RETOUR AUX DISCUSSIONS", BLACK);

        login.setOnClickListener(v -> loginUser());
        register.setOnClickListener(v -> showRegister());
        back.setOnClickListener(v -> returnToSms());
    }

    private void showRegister() {

        setupLayout();
        makeHeader();

        TextView heading = text(
                "CRÉER UN COMPTE", 21, GREEN);
        heading.setTypeface(null, Typeface.BOLD);
        layout.addView(heading);

        usernameInput = input("Nom d'utilisateur", 1);
        emailInput = input("Adresse e-mail", 33);

        passwordInput = input(
                "Mot de passe (8 caractères minimum)", 129);

        confirmInput = input(
                "Confirmer le mot de passe", 129);

        makeStatus();

        Button register = button(
                "CRÉER MON COMPTE", GREEN);

        Button back = button(
                "RETOUR À LA CONNEXION", BLUE);

        register.setOnClickListener(v -> registerUser());
        back.setOnClickListener(v -> showLogin());
    }

    private void loginUser() {

        String email =
                emailInput.getText().toString().trim();

        String password =
                passwordInput.getText().toString();

        if (email.isEmpty() || password.isEmpty()) {
            status.setText(
                    "Veuillez saisir votre e-mail et votre mot de passe.");
            return;
        }

        status.setText("Connexion en cours...");

        auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {

                    if (task.isSuccessful()) {
                        checkProfile();
                    } else {
                        status.setText(
                                "Connexion impossible. Vérifiez vos identifiants.");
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
                    "Le nom doit contenir entre 3 et 20 caractères.");
            return;
        }

        if (!android.util.Patterns.EMAIL_ADDRESS
                .matcher(email).matches()) {

            status.setText("Adresse e-mail invalide.");
            return;
        }

        if (password.length() < 8) {
            status.setText(
                    "Le mot de passe doit contenir au moins 8 caractères.");
            return;
        }

        if (!password.equals(confirm)) {
            status.setText(
                    "Les mots de passe ne correspondent pas.");
            return;
        }

        status.setText("Création du compte en cours...");

        auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {

                    if (task.isSuccessful()) {
                        saveProfile(username, email);
                    } else {
                        status.setText(
                                "Erreur : " +
                                (task.getException() == null
                                ? "Inscription impossible."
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

        status.setText("Chargement de votre profil...");

        db.collection("users")
                .document(user.getUid())
                .get()
                .addOnSuccessListener(document -> {

                    if (document.exists()) {

                        showNetPage(
                                document.getString("username"));

                    } else {
                        showRegisterProfile();
                    }
                })
                .addOnFailureListener(e -> {

                    status.setText(
                            "ERREUR FIRESTORE : " + e.getMessage());

                    Button retry = button("RÉESSAYER", BLUE);

                    retry.setOnClickListener(
                            v -> checkProfile());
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

        TextView heading = text(
                "VOTRE PROFIL", 21, GREEN);
        heading.setTypeface(null, Typeface.BOLD);
        layout.addView(heading);

        usernameInput = input(
                "Choisissez votre nom d'utilisateur", 1);

        makeStatus();

        Button save = button(
                "ENREGISTRER LE PROFIL", GREEN);

        save.setOnClickListener(v -> {

            String username =
                    usernameInput.getText().toString().trim();

            if (!username.matches("[A-Za-z0-9_]{3,20}")) {
                status.setText(
                        "Nom d'utilisateur invalide.");
                return;
            }

            saveProfile(username, user.getEmail());
        });
    }

    private void saveProfile(
            String username, String email) {

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {
            showLogin();
            return;
        }

        status.setText("Enregistrement du profil...");

        Map<String, Object> profile = new HashMap<>();

        profile.put("uid", user.getUid());
        profile.put("username", username);
        profile.put("email", email);
        profile.put(
                "createdAt",
                FieldValue.serverTimestamp());

        db.collection("users")
                .document(user.getUid())
                .set(profile)
                .addOnSuccessListener(unused ->
                        showNetPage(username))
                .addOnFailureListener(e ->
                        status.setText(
                                "ERREUR : " + e.getMessage()));
    }

    private void showNetPage(String username) {

        setupLayout();
        makeHeader();

        TextView heading = text(
                "YAPOLO NET", 25, BLUE);
        heading.setTypeface(null, Typeface.BOLD);
        heading.setPadding(0, 15, 0, 20);
        layout.addView(heading);

        TextView welcome = text(
                "Bienvenue, " +
                (username == null ? "" : username),
                18, GREEN);

        layout.addView(welcome);

        TextView description = text(
                "Messages, photos, fichiers audio et appels via Internet.",
                15, BLACK);

        description.setPadding(10, 20, 10, 25);
        layout.addView(description);

        TextView netStatus = text(
                "YAPOLO NET est en cours de développement.",
                15, BLUE);

        layout.addView(netStatus);

        Button back = button(
                "RETOUR AUX DISCUSSIONS", GREEN);

        back.setOnClickListener(
                v -> returnToSms());

        Button logout = button(
                "SE DÉCONNECTER", BLACK);

        logout.setOnClickListener(v -> {
            auth.signOut();
            returnToSms();
        });
    }
}
