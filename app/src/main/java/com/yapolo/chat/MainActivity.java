
package com.yapolo.chat;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Build;
import android.app.role.RoleManager;
import android.content.Intent;
import android.provider.Telephony;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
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

    private static final int REQUEST_SMS_ROLE = 501;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(GREEN);
        getWindow().setNavigationBarColor(BLACK);

        FirebaseApp.initializeApp(this);
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        showSimHome();
    }

    @Override
    public void onBackPressed() {
        showSimHome();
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

    // =====================================
    // YAPOLO SIM - PAGE PRINCIPALE
    // =====================================

    private void showSimHome() {

        setupLayout();

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.VERTICAL);
        brand.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = text("YAPOLO", 27, WHITE);
        title.setGravity(Gravity.LEFT);
        title.setTypeface(null, Typeface.BOLD);

        TextView title2 = text("CHAT", 25, YELLOW);
        title2.setGravity(Gravity.LEFT);
        title2.setTypeface(null, Typeface.BOLD);

        brand.addView(title);
        brand.addView(title2);

        top.addView(brand,
                new LinearLayout.LayoutParams(0, -2, 1));

        // BUTTON YAPOLO NET
        Button net = new Button(this);
        net.setText("🌐 YAPOLO NET  ›");
        net.setTextSize(14);
        net.setTextColor(WHITE);
        net.setTypeface(null, Typeface.BOLD);
        net.setAllCaps(false);
        net.setPadding(12, 8, 12, 8);
        net.setMinHeight(55);
        net.setBackground(shape(BLUE, 35));

        top.addView(net,
                new LinearLayout.LayoutParams(-2, 58));

        // HEADER GREEN
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(20, 22, 20, 25);
        header.setBackground(shape(GREEN, 28));
        header.addView(top);

        TextView slogan = text(
                "Connecter. Communiquer. Partager.",
                15, WHITE);
        slogan.setPadding(0, 15, 0, 0);
        header.addView(slogan);

        LinearLayout.LayoutParams hp =
                new LinearLayout.LayoutParams(-1, -2);
        hp.setMargins(0, 0, 0, 30);
        layout.addView(header, hp);

        // CHOISISSEZ UNE FONCTION
        TextView info = text(
                "Choisissez une fonction.",
                17, BLACK);
        info.setPadding(0, 0, 0, 22);
        layout.addView(info);

        // GRANDE CARTE YAPOLO SMS
        SmsFeatureCard smsCard = new SmsFeatureCard();

        LinearLayout.LayoutParams smsParams =
                new LinearLayout.LayoutParams(-1, 205);

        smsParams.setMargins(0, 0, 0, 0);

        layout.addView(smsCard, smsParams);

        // FOOTER
        TextView footer = text(
                "Yapolo Chat\nLa communauté de tous",
                17, GREEN);

        footer.setTypeface(null, Typeface.BOLD);
        footer.setPadding(0, 55, 0, 20);
        layout.addView(footer);

        net.setOnClickListener(v -> openNet());

        smsCard.setOnClickListener(v -> openSmsSection());
    }

    // =====================================
    // DESIGN DIAGONAL YAPOLO SMS
    // =====================================

    private class SmsFeatureCard extends View {

        private Paint paint;
        private Path path;

        public SmsFeatureCard() {
            super(MainActivity.this);

            paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            path = new Path();

            setClickable(true);
            setFocusable(true);
        }

        private void drawText(
                Canvas canvas,
                String value,
                float x,
                float y,
                float size,
                int color,
                boolean bold,
                Paint.Align align) {

            paint.reset();
            paint.setAntiAlias(true);
            paint.setColor(color);
            paint.setTextSize(size);
            paint.setTextAlign(align);

            paint.setTypeface(Typeface.create(
                    "sans-serif",
                    bold ? Typeface.BOLD : Typeface.NORMAL));

            canvas.drawText(value, x, y, paint);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            float sx = getWidth() / 800f;
            float sy = getHeight() / 300f;

            canvas.save();
            canvas.scale(sx, sy);

            // CARTE BLANCHE
            paint.setAntiAlias(true);
            paint.setColor(WHITE);
            paint.setStyle(Paint.Style.FILL);

            RectF card = new RectF(5, 5, 795, 295);
            canvas.drawRoundRect(card, 38, 38, paint);

            // LIMITES ARRONDIES
            Path clip = new Path();
            clip.addRoundRect(
                    card, 38, 38, Path.Direction.CW);

            canvas.save();
            canvas.clipPath(clip);

            // PARTIE VERTE GAUCHE
            paint.setColor(GREEN);
            paint.setStyle(Paint.Style.FILL);

            path.reset();
            path.moveTo(0, 0);
            path.lineTo(350, 0);
            path.lineTo(0, 300);
            path.close();

            canvas.drawPath(path, paint);

            // DIAGONALE VERTE INFERIEURE
            path.reset();
            path.moveTo(570, 300);
            path.lineTo(800, 205);
            path.lineTo(800, 300);
            path.close();

            paint.setColor(GREEN);
            canvas.drawPath(path, paint);

            // BANDE JAUNE
            path.reset();
            path.moveTo(620, 300);
            path.lineTo(800, 235);
            path.lineTo(800, 260);
            path.lineTo(675, 300);
            path.close();

            paint.setColor(YELLOW);
            canvas.drawPath(path, paint);

            // BULLE DE DISCUSSION
            paint.setColor(WHITE);
            paint.setStyle(Paint.Style.FILL);

            canvas.drawCircle(145, 125, 68, paint);

            path.reset();
            path.moveTo(105, 170);
            path.lineTo(82, 205);
            path.lineTo(132, 178);
            path.close();

            canvas.drawPath(path, paint);

            // TROIS POINTS DANS LA BULLE
            paint.setColor(GREEN);

            canvas.drawCircle(112, 125, 9, paint);
            canvas.drawCircle(145, 125, 9, paint);
            canvas.drawCircle(178, 125, 9, paint);

            // TEXTE YAPOLO SMS
            drawText(canvas, "YAPOLO",
                    435, 105, 51, GREEN,
                    true, Paint.Align.CENTER);

            drawText(canvas, "SMS",
                    435, 195, 94, GREEN,
                    true, Paint.Align.CENTER);

            drawText(canvas, "Messages par carte SIM",
                    435, 242, 29, BLACK,
                    false, Paint.Align.CENTER);

            // CERCLE BOUTON FLECHE
            paint.setColor(GREEN);
            paint.setStyle(Paint.Style.FILL);

            canvas.drawCircle(715, 125, 43, paint);

            // FLECHE BLANCHE
            paint.setColor(WHITE);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(9);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);

            path.reset();
            path.moveTo(706, 106);
            path.lineTo(725, 125);
            path.lineTo(706, 144);

            canvas.drawPath(path, paint);

            canvas.restore();

            // BORDER VERTE
            paint.setColor(GREEN);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(5);

            canvas.drawRoundRect(
                    card, 38, 38, paint);

            canvas.restore();
        }
    }

    // =====================================
    // SECTION SMS
    // =====================================

    private void openSmsSection() {

        String defaultSms =
                Telephony.Sms.getDefaultSmsPackage(this);

        if (getPackageName().equals(defaultSms)) {
            startActivity(
                    new Intent(this, SmsActivity.class));
            return;
        }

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
                        startActivity(
                                new Intent(this, SmsActivity.class));
                    }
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

            Toast.makeText(this,
                    "Impossible de demander le rôle SMS.",
                    Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data) {

        super.onActivityResult(
                requestCode, resultCode, data);

        if (requestCode == REQUEST_SMS_ROLE) {

            if (getPackageName().equals(
                    Telephony.Sms.getDefaultSmsPackage(this))) {

                startActivity(
                        new Intent(this, SmsActivity.class));

            } else {

                Toast.makeText(this,
                        "YAPOLO CHAT n'est pas l'application SMS par défaut.",
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    // =====================================
    // YAPOLO NET : CONNEXION ET INSCRIPTION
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
        Button back = button("RETOUR À YAPOLO SIM", BLACK);

        login.setOnClickListener(v -> loginUser());
        register.setOnClickListener(v -> showRegister());
        back.setOnClickListener(v -> showSimHome());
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

        TextView statusText = text(
                "YAPOLO NET est en cours de développement.",
                15, BLUE);

        layout.addView(statusText);

        Button back = button(
                "RETOUR À YAPOLO SIM", GREEN);

        back.setOnClickListener(
                v -> showSimHome());

        Button logout = button(
                "SE DÉCONNECTER", BLACK);

        logout.setOnClickListener(v -> {
            auth.signOut();
            showSimHome();
        });
    }
}
