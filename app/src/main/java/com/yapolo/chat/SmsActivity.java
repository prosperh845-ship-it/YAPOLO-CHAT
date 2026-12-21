
package com.yapolo.chat;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.Manifest;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Telephony;
import android.telephony.SmsManager;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Locale;

public class SmsActivity extends Activity {

    private LinearLayout mainLayout;
    private LinearLayout messagesLayout;
    private LinearLayout composerLayout;
    private ScrollView scrollView;
    private TextView subtitle;

    private final int SMS_PERMISSION_CODE = 100;

    private String currentNumber = null;
    private boolean conversationOpen = false;

    private SharedPreferences preferences;

    private static final String PREFS = "YAPOLO_SMS_SETTINGS";
    private static final String KEY_DELIVERY = "delivery_report";
    private static final String KEY_SENT_REPORT = "sent_report";

    private static final String ACTION_SENT =
            "com.yapolo.chat.SMS_SENT";

    private static final String ACTION_DELIVERED =
            "com.yapolo.chat.SMS_DELIVERED";

    private BroadcastReceiver smsStatusReceiver;

    private static class Conversation {
        String number;
        String body;
        long date;
        int type;

        Conversation(String number, String body, long date, int type) {
            this.number = number;
            this.body = body;
            this.date = date;
            this.type = type;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        preferences = getSharedPreferences(PREFS, MODE_PRIVATE);

        createInterface();

        if (checkSelfPermission(Manifest.permission.READ_SMS)
                != PackageManager.PERMISSION_GRANTED ||
            checkSelfPermission(Manifest.permission.SEND_SMS)
                != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(new String[]{
                    Manifest.permission.READ_SMS,
                    Manifest.permission.SEND_SMS
            }, SMS_PERMISSION_CODE);

        } else {
            loadMessages();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        registerSmsReceiver();
    }

    @Override
    protected void onPause() {
        super.onPause();

        if (smsStatusReceiver != null) {
            try {
                unregisterReceiver(smsStatusReceiver);
            } catch (Exception ignored) {
            }
            smsStatusReceiver = null;
        }
    }

    private GradientDrawable roundedBackground(
            int color, int radius) {

        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        return drawable;
    }

    private TextView makeText(
            String value, int size, int color, boolean bold) {

        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);

        if (bold) {
            text.setTypeface(null, Typeface.BOLD);
        }

        return text;
    }

    private void registerSmsReceiver() {

        if (smsStatusReceiver != null) return;

        smsStatusReceiver = new BroadcastReceiver() {

            @Override
            public void onReceive(Context context, Intent intent) {

                Uri messageUri = intent.getData();

                if (messageUri == null) return;

                if (ACTION_SENT.equals(intent.getAction())) {

                    if (getResultCode() == RESULT_OK) {

                        Toast.makeText(context,
                                "SMS envoyé avec succès.",
                                Toast.LENGTH_SHORT).show();

                    } else {

                        ContentValues values = new ContentValues();
                        values.put(Telephony.Sms.STATUS,
                                Telephony.Sms.STATUS_FAILED);

                        getContentResolver().update(
                                messageUri, values, null, null);

                        Toast.makeText(context,
                                "Échec de l'envoi du SMS.",
                                Toast.LENGTH_LONG).show();
                    }

                } else if (ACTION_DELIVERED.equals(intent.getAction())) {

                    ContentValues values = new ContentValues();
                    values.put(Telephony.Sms.STATUS,
                            Telephony.Sms.STATUS_COMPLETE);

                    getContentResolver().update(
                            messageUri, values, null, null);

                    Toast.makeText(context,
                            "Rapport de livraison reçu.",
                            Toast.LENGTH_SHORT).show();
                }

                if (conversationOpen && currentNumber != null) {
                    showConversation(currentNumber);
                } else {
                    loadMessages();
                }
            }
        };

        IntentFilter filter = new IntentFilter();
        filter.addAction(ACTION_SENT);
        filter.addAction(ACTION_DELIVERED);

        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(
                    smsStatusReceiver,
                    filter,
                    Context.RECEIVER_NOT_EXPORTED
            );
        } else {
            registerReceiver(smsStatusReceiver, filter);
        }
    }

    private void createInterface() {

        mainLayout = new LinearLayout(this);
        mainLayout.setOrientation(LinearLayout.VERTICAL);
        mainLayout.setPadding(12, 8, 12, 8);
        mainLayout.setBackgroundColor(Color.WHITE);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(8, 12, 8, 12);
        header.setBackground(
                roundedBackground(0xFF168447, 18));

        TextView title = makeText(
                "YAPOLO CHAT", 22, Color.WHITE, true);

        header.addView(title,
                new LinearLayout.LayoutParams(0, -2, 1));

        Button settings = new Button(this);
        settings.setText("⚙");
        settings.setTextSize(22);
        settings.setTextColor(Color.WHITE);
        settings.setBackgroundColor(Color.TRANSPARENT);
        settings.setOnClickListener(v -> showSmsSettings());

        header.addView(settings);

        mainLayout.addView(header);

        subtitle = makeText(
                "MESSAGES SMS", 17, 0xFF1769AA, true);

        subtitle.setPadding(8, 15, 8, 12);
        mainLayout.addView(subtitle);

        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);

        Button newMessage = new Button(this);
        newMessage.setText("+ Nouveau message");
        newMessage.setTextColor(Color.WHITE);
        newMessage.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                        0xFF168447));

        newMessage.setOnClickListener(
                v -> showNewMessageDialog());

        toolbar.addView(newMessage,
                new LinearLayout.LayoutParams(0, -2, 1));

        Button refresh = new Button(this);
        refresh.setText("↻");
        refresh.setTextSize(20);
        refresh.setOnClickListener(v -> {
            if (conversationOpen && currentNumber != null) {
                showConversation(currentNumber);
            } else {
                loadMessages();
            }
        });

        toolbar.addView(refresh);

        mainLayout.addView(toolbar);

        scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);

        messagesLayout = new LinearLayout(this);
        messagesLayout.setOrientation(LinearLayout.VERTICAL);
        messagesLayout.setPadding(3, 5, 3, 10);

        scrollView.addView(messagesLayout);

        mainLayout.addView(scrollView,
                new LinearLayout.LayoutParams(
                        -1, 0, 1));

        composerLayout = new LinearLayout(this);
        composerLayout.setOrientation(LinearLayout.VERTICAL);
        composerLayout.setPadding(5, 5, 5, 5);
        composerLayout.setVisibility(View.GONE);

        mainLayout.addView(composerLayout);

        Button back = new Button(this);
        back.setText("RETOUR À YAPOLO SIM");
        back.setOnClickListener(v -> finish());

        mainLayout.addView(back);

        setContentView(mainLayout);
    }

    private void loadMessages() {

        if (checkSelfPermission(Manifest.permission.READ_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        conversationOpen = false;
        currentNumber = null;

        subtitle.setText("CONVERSATIONS");
        composerLayout.setVisibility(View.GONE);
        messagesLayout.removeAllViews();

        Cursor cursor = null;

        LinkedHashMap<String, Conversation> conversations =
                new LinkedHashMap<>();

        try {

            cursor = getContentResolver().query(
                    Telephony.Sms.CONTENT_URI,
                    new String[]{
                            Telephony.Sms.ADDRESS,
                            Telephony.Sms.BODY,
                            Telephony.Sms.DATE,
                            Telephony.Sms.TYPE
                    },
                    null,
                    null,
                    Telephony.Sms.DATE + " DESC"
            );

            if (cursor == null) {
                addMessageText("Impossible de lire les messages.");
                return;
            }

            while (cursor.moveToNext()) {

                String number = cursor.getString(0);
                String body = cursor.getString(1);
                long date = cursor.getLong(2);
                int type = cursor.getInt(3);

                if (number == null || number.trim().isEmpty()) {
                    continue;
                }

                if (!conversations.containsKey(number)) {
                    conversations.put(number,
                            new Conversation(number, body, date, type));
                }
            }

            if (conversations.isEmpty()) {
                addMessageText("Aucune conversation SMS.");
                return;
            }

            for (Conversation conversation : conversations.values()) {
                addConversationCard(conversation);
            }

        } catch (Exception e) {
            addMessageText("Erreur : " + e.getMessage());

        } finally {
            if (cursor != null) cursor.close();
        }
    }

    private void addConversationCard(Conversation conversation) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(10, 12, 10, 12);
        card.setBackground(
                roundedBackground(0xFFF7F9F7, 18));

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(-1, -2);

        cardParams.setMargins(0, 4, 0, 5);
        card.setLayoutParams(cardParams);

        TextView avatar = makeText(
                conversation.number.substring(0, 1).toUpperCase(
                        Locale.getDefault()),
                20, Color.WHITE, true);

        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(
                roundedBackground(0xFF168447, 100));

        LinearLayout.LayoutParams avatarParams =
                new LinearLayout.LayoutParams(48, 48);

        avatarParams.setMargins(0, 0, 12, 0);
        card.addView(avatar, avatarParams);

        LinearLayout details = new LinearLayout(this);
        details.setOrientation(LinearLayout.VERTICAL);

        LinearLayout.LayoutParams detailsParams =
                new LinearLayout.LayoutParams(0, -2, 1);

        TextView number = makeText(
                conversation.number, 17, 0xFF1769AA, true);

        TextView body = makeText(
                conversation.body == null
                        ? "" : conversation.body,
                14, 0xFF333333, false);

        body.setMaxLines(1);

        details.addView(number);
        details.addView(body);

        card.addView(details, detailsParams);

        TextView date = makeText(
                formatShortDate(conversation.date),
                11, 0xFF777777, false);

        card.addView(date);

        card.setOnClickListener(v ->
                showConversation(conversation.number));

        messagesLayout.addView(card);
    }

    private void showConversation(String number) {

        conversationOpen = true;
        currentNumber = number;

        subtitle.setText(number);
        messagesLayout.removeAllViews();

        composerLayout.setVisibility(View.VISIBLE);

        Cursor cursor = null;

        try {

            cursor = getContentResolver().query(
                    Telephony.Sms.CONTENT_URI,
                    new String[]{
                            Telephony.Sms.BODY,
                            Telephony.Sms.DATE,
                            Telephony.Sms.TYPE,
                            Telephony.Sms.STATUS
                    },
                    Telephony.Sms.ADDRESS + "=?",
                    new String[]{number},
                    Telephony.Sms.DATE + " ASC"
            );

            if (cursor != null) {

                while (cursor.moveToNext()) {

                    String body = cursor.getString(0);
                    long date = cursor.getLong(1);
                    int type = cursor.getInt(2);
                    int status = cursor.getInt(3);

                    addChatBubble(body, date, type, status);
                }
            }

        } catch (Exception e) {
            addMessageText("Erreur de conversation.");

        } finally {
            if (cursor != null) cursor.close();
        }

        createComposer(number);

        scrollView.post(() ->
                scrollView.fullScroll(View.FOCUS_DOWN));
    }

    private void createComposer(String number) {

        composerLayout.removeAllViews();

        LinearLayout line = new LinearLayout(this);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setGravity(Gravity.CENTER_VERTICAL);

        EditText input = new EditText(this);
        input.setHint("Écrire votre message...");
        input.setTextSize(15);
        input.setMinLines(1);
        input.setMaxLines(4);
        input.setPadding(12, 8, 12, 8);
        input.setBackground(
                roundedBackground(0xFFF0F2F0, 30));

        line.addView(input,
                new LinearLayout.LayoutParams(0, -2, 1));

        Button send = new Button(this);
        send.setText("➤");
        send.setTextSize(20);
        send.setTextColor(Color.WHITE);
        send.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                        0xFF168447));

        send.setOnClickListener(v -> {

            String message =
                    input.getText().toString().trim();

            if (!message.isEmpty()) {
                sendSms(number, message);
                input.setText("");
            }
        });

        line.addView(send);

        composerLayout.addView(line);

        Button back = new Button(this);
        back.setText("← RETOUR AUX CONVERSATIONS");
        back.setOnClickListener(v -> loadMessages());

        composerLayout.addView(back);
    }

    private void addChatBubble(
            String body, long date, int type, int status) {

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);

        boolean sent =
                type == Telephony.Sms.MESSAGE_TYPE_SENT;

        row.setGravity(sent ? Gravity.RIGHT : Gravity.LEFT);

        TextView bubble = makeText(
                body == null ? "" : body,
                16, 0xFF171717, false);

        bubble.setPadding(15, 11, 15, 11);
        bubble.setMaxWidth(
                (int) (getResources().getDisplayMetrics().widthPixels
                        * 0.75));

        bubble.setBackground(
                roundedBackground(
                        sent ? 0xFFD8F1DF : 0xFFECECEC,
                        22));

        TextView info = makeText(
                formatShortDate(date),
                11, 0xFF777777, false);

        String statusText = "";

        if (sent) {
            if (status == Telephony.Sms.STATUS_FAILED) {
                statusText = " • Échec";
            } else if (status == Telephony.Sms.STATUS_COMPLETE) {
                statusText = " • ✓✓";
            } else {
                statusText = " • ✓";
            }
        }

        info.setText(formatShortDate(date) + statusText);

        row.addView(bubble);
        row.addView(info);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

        params.setMargins(0, 4, 0, 4);
        row.setLayoutParams(params);

        messagesLayout.addView(row);
    }

    private void showNewMessageDialog() {

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(20, 10, 20, 10);

        EditText number = new EditText(this);
        number.setHint("Numéro du destinataire");
        number.setInputType(3);

        layout.addView(number);

        new AlertDialog.Builder(this)
                .setTitle("NOUVEAU SMS")
                .setView(layout)
                .setPositiveButton("CONTINUER", (dialog, which) -> {

                    String recipient =
                            number.getText().toString().trim();

                    if (!recipient.isEmpty()) {
                        showConversation(recipient);
                    } else {
                        Toast.makeText(this,
                                "Entrez un numéro valide.",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("ANNULER", null)
                .show();
    }

    private void sendSms(String number, String message) {

        if (number.isEmpty() || message.isEmpty()) {
            Toast.makeText(this,
                    "Veuillez remplir le numéro et le message.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        if (checkSelfPermission(Manifest.permission.SEND_SMS)
                != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(new String[]{
                    Manifest.permission.SEND_SMS
            }, SMS_PERMISSION_CODE);

            return;
        }

        try {

            boolean sentEnabled =
                    preferences.getBoolean(KEY_SENT_REPORT, true);

            boolean deliveryEnabled =
                    preferences.getBoolean(KEY_DELIVERY, true);

            ContentValues values = new ContentValues();

            values.put(Telephony.Sms.ADDRESS, number);
            values.put(Telephony.Sms.BODY, message);
            values.put(Telephony.Sms.DATE, System.currentTimeMillis());
            values.put(Telephony.Sms.READ, 1);
            values.put(Telephony.Sms.TYPE,
                    Telephony.Sms.MESSAGE_TYPE_SENT);

            values.put(Telephony.Sms.STATUS,
                    deliveryEnabled
                    ? Telephony.Sms.STATUS_PENDING
                    : Telephony.Sms.STATUS_NONE);

            Uri sentUri = getContentResolver().insert(
                    Telephony.Sms.Sent.CONTENT_URI, values);

            if (sentUri == null) {
                Toast.makeText(this,
                        "Impossible d'enregistrer le SMS. Vérifiez que YAPOLO CHAT est l'application SMS par défaut.",
                        Toast.LENGTH_LONG).show();
                return;
            }

            int requestCode =
                    (int) (System.currentTimeMillis() & 0x7fffffff);

            SmsManager smsManager = SmsManager.getDefault();

            ArrayList<String> parts =
                    smsManager.divideMessage(message);

            ArrayList<PendingIntent> sentIntents =
                    new ArrayList<>();

            ArrayList<PendingIntent> deliveryIntents =
                    new ArrayList<>();

            for (int i = 0; i < parts.size(); i++) {

                PendingIntent sentPending = null;

                if (sentEnabled) {

                    Intent sentIntent = new Intent(ACTION_SENT);
                    sentIntent.setPackage(getPackageName());
                    sentIntent.setData(sentUri);

                    sentPending = PendingIntent.getBroadcast(
                            this,
                            requestCode + i,
                            sentIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT |
                            PendingIntent.FLAG_IMMUTABLE
                    );
                }

                sentIntents.add(sentPending);

                PendingIntent deliveryPending = null;

                if (deliveryEnabled) {

                    Intent deliveredIntent =
                            new Intent(ACTION_DELIVERED);

                    deliveredIntent.setPackage(getPackageName());
                    deliveredIntent.setData(sentUri);

                    deliveryPending = PendingIntent.getBroadcast(
                            this,
                            requestCode + 1000 + i,
                            deliveredIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT |
                            PendingIntent.FLAG_IMMUTABLE
                    );
                }

                deliveryIntents.add(deliveryPending);
            }

            if (parts.size() > 1) {

                smsManager.sendMultipartTextMessage(
                        number,
                        null,
                        parts,
                        sentEnabled ? sentIntents : null,
                        deliveryEnabled ? deliveryIntents : null
                );

            } else {

                smsManager.sendTextMessage(
                        number,
                        null,
                        message,
                        sentEnabled ? sentIntents.get(0) : null,
                        deliveryEnabled
                                ? deliveryIntents.get(0) : null
                );
            }

            Toast.makeText(this,
                    "SMS en cours d'envoi...",
                    Toast.LENGTH_SHORT).show();

            showConversation(number);

        } catch (Exception e) {

            Toast.makeText(this,
                    "Erreur d'envoi : " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void showSmsSettings() {

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(20, 15, 20, 10);

        CheckBox sentReport = new CheckBox(this);
        sentReport.setText("Rapport d'envoi");
        sentReport.setChecked(
                preferences.getBoolean(KEY_SENT_REPORT, true));

        CheckBox deliveryReport = new CheckBox(this);
        deliveryReport.setText("Rapport de livraison");
        deliveryReport.setChecked(
                preferences.getBoolean(KEY_DELIVERY, true));

        layout.addView(sentReport);
        layout.addView(deliveryReport);

        new AlertDialog.Builder(this)
                .setTitle("PARAMÈTRES SMS")
                .setView(layout)
                .setPositiveButton("ENREGISTRER", (dialog, which) -> {

                    preferences.edit()
                            .putBoolean(KEY_SENT_REPORT,
                                    sentReport.isChecked())
                            .putBoolean(KEY_DELIVERY,
                                    deliveryReport.isChecked())
                            .apply();

                    Toast.makeText(this,
                            "Paramètres enregistrés.",
                            Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("ANNULER", null)
                .show();
    }

    private String formatShortDate(long date) {

        SimpleDateFormat format;

        if (android.text.format.DateUtils.isToday(date)) {
            format = new SimpleDateFormat(
                    "HH:mm", Locale.getDefault());
        } else {
            format = new SimpleDateFormat(
                    "dd/MM HH:mm", Locale.getDefault());
        }

        return format.format(new Date(date));
    }

    private void addMessageText(String text) {

        TextView view = makeText(
                text, 16, 0xFF171717, false);

        view.setPadding(10, 20, 10, 20);
        messagesLayout.addView(view);
    }

    @Override
    public void onBackPressed() {

        if (conversationOpen) {
            loadMessages();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode, permissions, grantResults);

        if (requestCode == SMS_PERMISSION_CODE) {

            boolean granted = grantResults.length > 0;

            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    granted = false;
                    break;
                }
            }

            if (granted) {
                loadMessages();
            } else {
                Toast.makeText(this,
                        "Les autorisations SMS sont nécessaires.",
                        Toast.LENGTH_LONG).show();
            }
        }
    }
}
