
package com.yapolo.chat;

import android.app.Activity;
import android.app.AlertDialog;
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(GREEN);
        getWindow().setNavigationBarColor(BLACK);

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

    private GradientDrawable borderShape(
            int color, int strokeColor, int radius) {

        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        d.setStroke(3, strokeColor);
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

    private void showLogin() {
        setupLayout();
        makeHeader();

        TextView heading = text("BON RETOUR", 21, GREEN);
        heading.setTypeface(null, Typeface.BOLD);
        layout.addView(heading);

        TextView info = text(
                "Connectez-vous à votre compte YAPOLO CHAT.",
                15, BLACK);
        info.setPadding(0, 8, 0, 15);
        layout.addView(info);

        emailInput = input("Adresse e-mail", 33);
        passwordInput = input("Mot de passe", 129);

        makeStatus();

        Button login = button("SE CONNECTER", GREEN);

        TextView change = text(
                "Vous n'avez pas de compte ? Inscrivez-vous ici.",
                15, BLUE);
        change.setPadding(0, 20, 0, 15);
        layout.addView(change);

        change.setOnClickListener(v -> showRegister());
        login.setOnClickListener(v -> loginUser());
    }

    private void showRegister() {
        setupLayout();
        makeHeader();

        TextView heading = text("CRÉER UN COMPTE", 21, GREEN);
        heading.setTypeface(null, Typeface.BOLD);
        layout.addView(heading);

        TextView info = text(
                "Créez gratuitement votre compte.",
                15, BLACK);
        info.setPadding(0, 8, 0, 15);
        layout.addView(info);

        usernameInput = input(
                "Nom d'utilisateur (3 à 20 caractères)", 1);
        emailInput = input("Adresse e-mail", 33);
        passwordInput = input(
                "Mot de passe (8 caractères minimum)", 129);
        confirmInput = input("Confirmer le mot de passe", 129);

        makeStatus();

        Button register = button("CRÉER MON COMPTE", GREEN);

        TextView change = text(
                "Vous avez déjà un compte ? Connectez-vous ici.",
                15, BLUE);
        change.setPadding(0, 20, 0, 15);
        layout.addView(change);

        change.setOnClickListener(v -> showLogin());
        register.setOnClickListener(v -> registerUser());
    }

    private void loginUser() {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();

        if (email.isEmpty() || password.isEmpty()) {
            status.setText(
                    "Veuillez saisir votre adresse e-mail et votre mot de passe.");
            return;
        }

        status.setText("Connexion en cours...");

        auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        checkProfile();
                    } else {
                        status.setText(
                                "Connexion impossible. Vérifiez votre e-mail et votre mot de passe.");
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
                    "Le nom d'utilisateur doit contenir entre 3 et 20 caractères.");
            return;
        }

        if (email.isEmpty() ||
                !android.util.Patterns.EMAIL_ADDRESS
                        .matcher(email).matches()) {
            status.setText("Veuillez saisir une adresse e-mail valide.");
            return;
        }

        if (password.length() < 8) {
            status.setText(
                    "Le mot de passe doit contenir au moins 8 caractères.");
            return;
        }

        if (!password.equals(confirm)) {
            status.setText("Les mots de passe ne correspondent pas.");
            return;
        }

        status.setText("Création de votre compte en cours...");

        auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        saveProfile(username, email);
                    } else {
                        status.setText("ERREUR D'INSCRIPTION : " +
                                (task.getException() == null
                                ? "Erreur inconnue"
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

        status.setText("Recherche de votre compte en cours...");

        db.collection("users")
                .document(user.getUid())
                .get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) {
                        showSimHome(
                                document.getString("username"));
                    } else {
                        showRegisterProfile();
                    }
                })
                .addOnFailureListener(e -> {
                    status.setText(
                            "ERREUR FIRESTORE : " + e.getMessage());

                    Button retry = button("RÉESSAYER", BLUE);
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

        TextView heading = text("VOTRE PROFIL", 21, GREEN);
        heading.setTypeface(null, Typeface.BOLD);
        layout.addView(heading);

        usernameInput = input("Choisissez votre nom d'utilisateur", 1);

        makeStatus();

        Button save = button("ENREGISTRER LE PROFIL", GREEN);

        save.setOnClickListener(v -> {
            String username =
                    usernameInput.getText().toString().trim();

            if (!username.matches("[A-Za-z0-9_]{3,20}")) {
                status.setText(
                        "Le nom d'utilisateur doit contenir entre 3 et 20 caractères.");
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

        status.setText("Enregistrement de votre profil...");

        Map<String, Object> profile = new HashMap<>();
        profile.put("uid", user.getUid());
        profile.put("username", username);
        profile.put("email", email);
        profile.put("createdAt", FieldValue.serverTimestamp());

        db.collection("users")
                .document(user.getUid())
                .set(profile)
                .addOnSuccessListener(unused ->
                        showSimHome(username))
                .addOnFailureListener(e ->
                        status.setText(
                                "ERREUR D'ENREGISTREMENT : " + e.getMessage()));
    }

    // PAGE PRINCIPALE : YAPOLO SIM

    private void showSimHome(String username) {
        setupLayout();

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.VERTICAL);
        brand.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = text("YAPOLO", 27, WHITE);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.LEFT);

        TextView title2 = text("CHAT", 25, YELLOW);
        title2.setTypeface(null, Typeface.BOLD);
        title2.setGravity(Gravity.LEFT);

        brand.addView(title);
        brand.addView(title2);

        top.addView(brand, new LinearLayout.LayoutParams(
                0, -2, 1));

        Button net = new Button(this);
        net.setText("🌐 YAPOLO NET  ›");
        net.setTextSize(14);
        net.setTextColor(WHITE);
        net.setTypeface(null, Typeface.BOLD);
        net.setAllCaps(false);
        net.setPadding(12, 8, 12, 8);
        net.setMinHeight(55);
        net.setBackground(shape(BLUE, 35));

        top.addView(net, new LinearLayout.LayoutParams(
                -2, 58));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(20, 22, 20, 25);
        header.setBackground(shape(GREEN, 28));
        header.addView(top);

        TextView slogan = text(
                "Connecter. Communiquer. Partager.",
                15, WHITE);
        slogan.setTypeface(null, Typeface.ITALIC);
        slogan.setPadding(0, 15, 0, 0);
        header.addView(slogan);

        LinearLayout.LayoutParams headerParams =
                new LinearLayout.LayoutParams(-1, -2);
        headerParams.setMargins(0, 0, 0, 30);
        layout.addView(header, headerParams);

        TextView welcome = text(
                "BIENVENUE, " +
                (username == null ? "" : username),
                20, GREEN);
        welcome.setTypeface(null, Typeface.BOLD);
        welcome.setPadding(0, 5, 0, 15);
        layout.addView(welcome);

        TextView info = text(
                "Choisissez une fonction.",
                16, BLACK);
        info.setPadding(0, 0, 0, 22);
        layout.addView(info);

        LinearLayout cards = new LinearLayout(this);
        cards.setOrientation(LinearLayout.HORIZONTAL);
        cards.setGravity(Gravity.CENTER);
        cards.setWeightSum(2);

        LinearLayout sms = featureCard(
                "SMS", "Messages par carte SIM",
                "💬", GREEN);

        LinearLayout call = featureCard(
                "APPEL", "Appels avec votre carte SIM",
                "☎", BLUE);

        cards.addView(sms, new LinearLayout.LayoutParams(
                0, 245, 1));

        View space = new View(this);
        cards.addView(space, new LinearLayout.LayoutParams(
                12, 1));

        cards.addView(call, new LinearLayout.LayoutParams(
                0, 245, 1));

        layout.addView(cards);

        TextView footer = text(
                "Yapolo Chat\nLa communauté de tous",
                17, GREEN);
        footer.setTypeface(null, Typeface.BOLD);
        footer.setPadding(0, 65, 0, 20);
        layout.addView(footer);

        net.setOnClickListener(v -> showNetPage(username));

        sms.setOnClickListener(v -> askNumber(true));
        call.setOnClickListener(v -> askNumber(false));

        Button logout = button("SE DÉCONNECTER", BLACK);
        logout.setOnClickListener(v -> {
            auth.signOut();
            showLogin();
        });
    }

    private LinearLayout featureCard(
            String name, String description,
            String symbol, int color) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(8, 15, 8, 15);
        card.setBackground(borderShape(
                WHITE, color, 25));
        card.setClickable(true);
        card.setFocusable(true);

        TextView icon = text(symbol, 43, color);
        icon.setTypeface(null, Typeface.BOLD);
        icon.setPadding(0, 10, 0, 15);
        card.addView(icon);

        TextView heading = text(name, 22, color);
        heading.setTypeface(null, Typeface.BOLD);
        card.addView(heading);

        TextView detail = text(description, 13, BLACK);
        detail.setPadding(3, 12, 3, 12);
        card.addView(detail);

        TextView arrow = text("›", 35, WHITE);
        arrow.setBackground(shape(color, 30));

        LinearLayout.LayoutParams arrowParams =
                new LinearLayout.LayoutParams(55, 45);
        arrowParams.gravity = Gravity.CENTER;
        arrowParams.setMargins(0, 10, 0, 0);
        card.addView(arrow, arrowParams);

        return card;
    }

    // NUMÉRO POUR SMS OU APPEL

    private void askNumber(boolean isSms) {
        EditText number = new EditText(this);
        number.setHint("Saisissez le numéro de téléphone");
        number.setInputType(3);
        number.setSingleLine(true);
        number.setTextSize(18);
        number.setPadding(15, 12, 15, 12);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(isSms ? "SMS" : "APPEL")
                .setMessage("Entrez le numéro de téléphone souhaité.")
                .setView(number)
                .setNegativeButton("ANNULER", null)
                .setPositiveButton("CONTINUER", null)
                .create();

        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> {
                        String phone = number.getText()
                                .toString().trim();

                        if (phone.isEmpty()) {
                            number.setError(
                                    "Veuillez saisir un numéro de téléphone.");
                            return;
                        }

                        dialog.dismiss();

                        if (isSms) {
                            openSms(phone);
                        } else {
                            openDialer(phone);
                        }
                    });
        });

        dialog.show();
    }

    private void openSms(String phone) {
        try {
            Intent intent = new Intent(
                    Intent.ACTION_SENDTO,
                    Uri.parse("smsto:" + Uri.encode(phone)));

            startActivity(intent);

        } catch (Exception e) {
            Toast.makeText(this,
                    "Aucune application SMS disponible.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void openDialer(String phone) {
        try {
            Intent intent = new Intent(
                    Intent.ACTION_DIAL,
                    Uri.parse("tel:" + Uri.encode(phone)));

            startActivity(intent);

        } catch (Exception e) {
            Toast.makeText(this,
                    "Aucune application d'appel disponible.",
                    Toast.LENGTH_LONG).show();
        }
    }

    // YAPOLO NET : PAGE INTÉGRÉE À YAPOLO SIM

    private void showNetPage(String username) {
        setupLayout();

        makeHeader();

        TextView heading = text(
                "YAPOLO NET", 25, BLUE);
        heading.setTypeface(null, Typeface.BOLD);
        heading.setPadding(0, 15, 0, 20);
        layout.addView(heading);

        TextView info = text(
                "Bienvenue dans YAPOLO NET.",
                18, GREEN);
        layout.addView(info);

        TextView description = text(
                "Cette section permettra d'envoyer des messages, "
                + "des fichiers audio et des photos, ainsi que de "
                + "passer des appels via Internet.",
                15, BLACK);
        description.setPadding(10, 20, 10, 25);
        layout.addView(description);

        TextView statusText = text(
                "YAPOLO NET est en cours de développement.",
                15, BLUE);
        layout.addView(statusText);

        Button back = button(
                "‹  RETOUR À YAPOLO SIM", GREEN);

        back.setOnClickListener(v ->
                showSimHome(username));
    }
}
