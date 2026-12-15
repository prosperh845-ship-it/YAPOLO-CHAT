
package com.yapolo.chat;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.Manifest;
import android.content.pm.PackageManager;
import android.telephony.SmsManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.Telephony;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class SmsActivity extends Activity {

    private LinearLayout mainLayout;
    private LinearLayout messagesLayout;

    private final int SMS_PERMISSION_CODE = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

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

    private void createInterface() {

        mainLayout = new LinearLayout(this);
        mainLayout.setOrientation(LinearLayout.VERTICAL);
        mainLayout.setPadding(16, 16, 16, 16);
        mainLayout.setBackgroundColor(0xFFFFFFFF);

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
        newMessage.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(0xFF168447));
        newMessage.setTextColor(0xFFFFFFFF);
        newMessage.setOnClickListener(v -> showNewMessageDialog());

        mainLayout.addView(newMessage);

        Button refresh = new Button(this);
        refresh.setText("ACTUALISER LES MESSAGES");
        refresh.setOnClickListener(v -> loadMessages());
        mainLayout.addView(refresh);

        TextView subtitle = new TextView(this);
        subtitle.setText("MESSAGES REÇUS");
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
                new LinearLayout.LayoutParams(
                        -1, 0, 1));

        Button back = new Button(this);
        back.setText("RETOUR À YAPOLO SIM");
        back.setOnClickListener(v -> finish());

        mainLayout.addView(back);

        setContentView(mainLayout);
    }

    private void loadMessages() {

        if (checkSelfPermission(Manifest.permission.READ_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this,
                    "Autorisez la lecture des SMS.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        messagesLayout.removeAllViews();

        Cursor cursor = null;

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

            if (cursor == null || cursor.getCount() == 0) {
                addMessageText("Aucun message SMS trouvé.");
                return;
            }

            int count = 0;

            while (cursor.moveToNext() && count < 100) {

                String address = cursor.getString(0);
                String body = cursor.getString(1);
                long date = cursor.getLong(2);
                int type = cursor.getInt(3);

                String direction =
                        type == Telephony.Sms.MESSAGE_TYPE_INBOX
                        ? "REÇU"
                        : "ENVOYÉ";

                String dateText = new SimpleDateFormat(
                        "dd/MM/yyyy HH:mm",
                        Locale.getDefault()
                ).format(new Date(date));

                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(12, 12, 12, 12);
                card.setBackgroundColor(0xFFF1F5F2);

                LinearLayout.LayoutParams params =
                        new LinearLayout.LayoutParams(-1, -2);
                params.setMargins(0, 5, 0, 8);

                card.setLayoutParams(params);

                TextView info = new TextView(this);
                info.setText(direction + " : " +
                        (address == null ? "Inconnu" : address) +
                        "\n" + dateText);
                info.setTextColor(0xFF1769AA);
                info.setTextSize(14);
                info.setTypeface(null, 1);

                TextView message = new TextView(this);
                message.setText(body == null ? "" : body);
                message.setTextColor(0xFF171717);
                message.setTextSize(16);
                message.setPadding(0, 8, 0, 8);

                card.addView(info);
                card.addView(message);

                if (type == Telephony.Sms.MESSAGE_TYPE_INBOX) {
                    Button reply = new Button(this);
                    reply.setText("RÉPONDRE");

                    String number = address;

                    reply.setOnClickListener(v ->
                            showReplyDialog(number));

                    card.addView(reply);
                }

                messagesLayout.addView(card);
                count++;
            }

        } catch (Exception e) {
            addMessageText("Erreur de lecture des SMS : " +
                    e.getMessage());
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }

    private void addMessageText(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(16);
        view.setTextColor(0xFF171717);
        view.setPadding(10, 15, 10, 15);
        messagesLayout.addView(view);
    }

    private void showNewMessageDialog() {

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(20, 10, 20, 10);

        EditText number = new EditText(this);
        number.setHint("Numéro du destinataire");
        number.setInputType(3);

        EditText message = new EditText(this);
        message.setHint("Écrire votre message");
        message.setMinLines(3);
        message.setGravity(Gravity.TOP);

        layout.addView(number);
        layout.addView(message);

        new AlertDialog.Builder(this)
                .setTitle("NOUVEAU SMS")
                .setView(layout)
                .setPositiveButton("ENVOYER", (dialog, which) ->
                        sendSms(
                                number.getText().toString().trim(),
                                message.getText().toString().trim()
                        ))
                .setNegativeButton("ANNULER", null)
                .show();
    }

    private void showReplyDialog(String number) {

        EditText message = new EditText(this);
        message.setHint("Écrire votre réponse");
        message.setMinLines(3);

        new AlertDialog.Builder(this)
                .setTitle("RÉPONDRE À " + number)
                .setView(message)
                .setPositiveButton("ENVOYER", (dialog, which) ->
                        sendSms(
                                number,
                                message.getText().toString().trim()
                        ))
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
            SmsManager smsManager = SmsManager.getDefault();
            smsManager.sendTextMessage(
                    number,
                    null,
                    message,
                    null,
                    null
            );

            Toast.makeText(this,
                    "SMS envoyé à l'opérateur.",
                    Toast.LENGTH_LONG).show();

        } catch (Exception e) {
            Toast.makeText(this,
                    "Erreur d'envoi : " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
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
