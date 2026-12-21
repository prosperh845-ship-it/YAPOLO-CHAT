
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
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Telephony;
import android.telephony.SmsManager;
import android.view.Gravity;
import android.widget.*;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Locale;

public class SmsActivity extends Activity {

    private LinearLayout mainLayout;
    private LinearLayout messagesLayout;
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
        mainLayout.setPadding(16, 16, 16, 16);
        mainLayout.setBackgroundColor(Color.WHITE);

        TextView title = new TextView(this);
        title.setText("YAPOLO CHAT - SMS");
        title.setTextSize(23);
        title.setTextColor(0xFF168447);
        title.setGravity(Gravity.CENTER);
        title.setPadding(5, 15, 5, 20);
        title.setTypeface(null, 1);

        mainLayout.addView(title);

        Button newMessage = new Button(this);
        newMessage.setText("NOUVEAU MESSAGE");
        newMessage.setTextColor(Color.WHITE);
        newMessage.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(0xFF168447));

        newMessage.setOnClickListener(v -> showNewMessageDialog());
        mainLayout.addView(newMessage);

        Button settings = new Button(this);
        settings.setText("PARAMÈTRES SMS");
        settings.setOnClickListener(v -> showSmsSettings());
        mainLayout.addView(settings);

        subtitle = new TextView(this);
        subtitle.setText("MESSAGERIE");
        subtitle.setTextSize(17);
        subtitle.setTextColor(0xFF1769AA);
        subtitle.setPadding(5, 18, 5, 10);
        subtitle.setTypeface(null, 1);

        mainLayout.addView(subtitle);

        ScrollView scrollView = new ScrollView(this);

        messagesLayout = new LinearLayout(this);
        messagesLayout.setOrientation(LinearLayout.VERTICAL);

        scrollView.addView(messagesLayout);

        mainLayout.addView(scrollView,
                new LinearLayout.LayoutParams(-1, 0, 1));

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
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(14, 12, 14, 12);
        card.setBackgroundColor(0xFFF1F5F2);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

        params.setMargins(0, 5, 0, 8);
        card.setLayoutParams(params);

        TextView number = new TextView(this);
        number.setText(conversation.number);
        number.setTextSize(18);
        number.setTextColor(0xFF1769AA);
        number.setTypeface(null, 1);

        TextView body = new TextView(this);
        body.setText(conversation.body == null
                ? "" : conversation.body);
        body.setTextSize(16);
        body.setTextColor(0xFF171717);
        body.setMaxLines(2);
        body.setPadding(0, 7, 0, 7);

        TextView date = new TextView(this);
        date.setText(formatDate(conversation.date));
        date.setTextColor(0xFF777777);
        date.setTextSize(12);

        card.addView(number);
        card.addView(body);
        card.addView(date);

        card.setOnClickListener(v ->
                showConversation(conversation.number));

        messagesLayout.addView(card);
    }

    private void showConversation(String number) {

        conversationOpen = true;
        currentNumber = number;

        subtitle.setText("CONVERSATION : " + number);
        messagesLayout.removeAllViews();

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

        LinearLayout composer = new LinearLayout(this);
        composer.setOrientation(LinearLayout.VERTICAL);
        composer.setPadding(0, 10, 0, 5);

        EditText input = new EditText(this);
        input.setHint("Écrire votre message...");
        input.setMinLines(2);
        input.setGravity(Gravity.TOP);

        Button send = new Button(this);
        send.setText("ENVOYER");
        send.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(0xFF168447));
        send.setTextColor(Color.WHITE);

        send.setOnClickListener(v -> {

            String message = input.getText().toString().trim();

            if (!message.isEmpty()) {
                sendSms(number, message);
                input.setText("");
            }
        });

        Button back = new Button(this);
        back.setText("RETOUR AUX CONVERSATIONS");
        back.setOnClickListener(v -> loadMessages());

        composer.addView(input);
        composer.addView(send);
        composer.addView(back);

        messagesLayout.addView(composer);
    }

    private void addChatBubble(
            String body, long date, int type, int status) {

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);

        boolean sent = type == Telephony.Sms.MESSAGE_TYPE_SENT;

        row.setGravity(sent ? Gravity.RIGHT : Gravity.LEFT);

        TextView bubble = new TextView(this);
        bubble.setText(body == null ? "" : body);
        bubble.setTextSize(16);
        bubble.setTextColor(0xFF171717);
        bubble.setPadding(14, 10, 14, 10);

        bubble.setBackgroundColor(
                sent ? 0xFFD8F1DF : 0xFFECECEC);

        TextView info = new TextView(this);
        info.setText(formatDate(date));
        info.setTextSize(11);
        info.setTextColor(0xFF777777);
        info.setPadding(5, 3, 5, 5);

        row.addView(bubble);
        row.addView(info);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        -2, -2);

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

            ContentValues values = new ContentValues();

            values.put(Telephony.Sms.ADDRESS, number);
            values.put(Telephony.Sms.BODY, message);
            values.put(Telephony.Sms.DATE, System.currentTimeMillis());
            values.put(Telephony.Sms.READ, 1);
            values.put(Telephony.Sms.TYPE,
                    Telephony.Sms.MESSAGE_TYPE_SENT);

            boolean deliveryEnabled =
                    preferences.getBoolean(KEY_DELIVERY, true);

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

            int requestCode = (int) (System.currentTimeMillis() & 0x7fffffff);

            Intent sentIntent = new Intent(ACTION_SENT);
            sentIntent.setData(Uri.parse(
                    "yapolo://sent/" + requestCode));

            PendingIntent sentPending = PendingIntent.getBroadcast(
                    this,
                    requestCode,
                    sentIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT |
                    PendingIntent.FLAG_IMMUTABLE
            );

            PendingIntent deliveredPending = null;

            if (deliveryEnabled) {

                Intent deliveredIntent = new Intent(ACTION_DELIVERED);
                deliveredIntent.setData(Uri.parse(
                        "yapolo://delivered/" + requestCode));

                deliveredPending = PendingIntent.getBroadcast(
                        this,
                        requestCode + 1,
                        deliveredIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT |
                        PendingIntent.FLAG_IMMUTABLE
                );
            }

            SmsManager smsManager = SmsManager.getDefault();

            ArrayList<String> parts =
                    smsManager.divideMessage(message);

            ArrayList<PendingIntent> sentIntents = new ArrayList<>();
            ArrayList<PendingIntent> deliveryIntents = new ArrayList<>();

            for (int i = 0; i < parts.size(); i++) {
                sentIntents.add(sentPending);

                if (deliveredPending != null) {
                    deliveryIntents.add(deliveredPending);
                }
            }

            if (parts.size() > 1) {

                smsManager.sendMultipartTextMessage(
                        number,
                        null,
                        parts,
                        sentIntents,
                        deliveryEnabled ? deliveryIntents : null
                );

            } else {

                smsManager.sendTextMessage(
                        number,
                        null,
                        message,
                        sentPending,
                        deliveredPending
                );
            }

            Toast.makeText(this,
                    "SMS en cours d'envoi...",
                    Toast.LENGTH_SHORT).show();

            if (conversationOpen) {
                showConversation(number);
            } else {
                loadMessages();
            }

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

    private String formatDate(long date) {

        return new SimpleDateFormat(
                "dd/MM/yyyy HH:mm",
                Locale.getDefault()
        ).format(new Date(date));
    }

    private void addMessageText(String text) {

        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(16);
        view.setTextColor(0xFF171717);
        view.setPadding(10, 15, 10, 15);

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

            boolean granted = true;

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
