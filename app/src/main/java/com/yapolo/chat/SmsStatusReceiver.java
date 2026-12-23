
package com.yapolo.chat;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import android.util.Log;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class SmsStatusReceiver extends BroadcastReceiver {

    private static final String TAG = "YAPOLO_SMS";

    public static final String ACTION_SENT =
            "com.yapolo.chat.SMS_SENT";

    public static final String ACTION_DELIVERED =
            "com.yapolo.chat.SMS_DELIVERED";

    public static final String ACTION_STATUS_UPDATED =
            "com.yapolo.chat.STATUS_UPDATED";

    public static final String EXTRA_PART_INDEX = "part_index";
    public static final String EXTRA_PART_COUNT = "part_count";

    private static final String PREFS_NAME =
            "YAPOLO_SMS_DELIVERY_TRACKER";

    private static final String SENT_PREFIX = "sent_";
    private static final String DELIVERY_PREFIX = "delivery_";

    private static class SentResult {
        boolean complete;
        boolean failed;
    }

    @Override
    public void onReceive(Context context, Intent intent) {

        if (intent == null) return;

        String action = intent.getAction();
        Uri messageUri = intent.getData();

        if (messageUri == null) {
            Log.e(TAG, "Message URI manquant.");
            return;
        }

        try {

            if (ACTION_SENT.equals(action)) {

                int partIndex = intent.getIntExtra(
                        EXTRA_PART_INDEX, 0
                );

                int partCount = intent.getIntExtra(
                        EXTRA_PART_COUNT, 1
                );

                if (partCount < 1) partCount = 1;

                if (partIndex < 0 || partIndex >= partCount) {
                    Log.e(TAG, "Index de partie invalide.");
                    return;
                }

                boolean success =
                        getResultCode() == Activity.RESULT_OK;

                SentResult result = registerSentPart(
                        context,
                        messageUri,
                        partIndex,
                        partCount,
                        success
                );

                Log.d(TAG,
                        "Rapport d'envoi partie "
                                + (partIndex + 1)
                                + "/"
                                + partCount
                                + " : "
                                + (success ? "OK" : "ÉCHEC"));

                if (result.complete) {

                    int currentStatus =
                            getCurrentStatus(context, messageUri);

                    if (result.failed) {

                        if (currentStatus !=
                                Telephony.Sms.STATUS_COMPLETE) {

                            updateStatus(
                                    context,
                                    messageUri,
                                    Telephony.Sms.STATUS_FAILED
                            );
                        }

                        Log.e(TAG,
                                "Au moins une partie du SMS a échoué.");

                    } else {

                        if (currentStatus !=
                                Telephony.Sms.STATUS_COMPLETE) {

                            updateStatus(
                                    context,
                                    messageUri,
                                    Telephony.Sms.STATUS_NONE
                            );
                        }

                        Log.d(TAG,
                                "Toutes les parties du SMS ont été envoyées.");
                    }

                } else {

                    Log.d(TAG,
                            "En attente des autres rapports d'envoi.");
                }

                notifyActivity(context);
                return;
            }

            if (ACTION_DELIVERED.equals(action)) {

                byte[] pdu = intent.getByteArrayExtra("pdu");

                if (pdu == null) {
                    Log.e(TAG, "Rapport de livraison sans PDU.");
                    return;
                }

                String format = intent.getStringExtra("format");

                SmsMessage report;

                if (format != null) {
                    report = SmsMessage.createFromPdu(pdu, format);
                } else {
                    report = SmsMessage.createFromPdu(pdu);
                }

                if (report == null) {
                    Log.e(TAG, "Rapport SMS impossible à lire.");
                    return;
                }

                int deliveryStatus = report.getStatus();

                // 0 à 31 : livraison confirmée.
                if (deliveryStatus < 0 || deliveryStatus > 31) {

                    Log.w(TAG,
                            "Livraison non confirmée. Statut : "
                                    + deliveryStatus);

                    notifyActivity(context);
                    return;
                }

                int partIndex = intent.getIntExtra(
                        EXTRA_PART_INDEX, 0
                );

                int partCount = intent.getIntExtra(
                        EXTRA_PART_COUNT, 1
                );

                if (partCount < 1) partCount = 1;

                if (partIndex < 0 || partIndex >= partCount) {
                    Log.e(TAG, "Index de livraison invalide.");
                    return;
                }

                boolean allDelivered = registerDeliveredPart(
                        context,
                        messageUri,
                        partIndex,
                        partCount
                );

                if (allDelivered) {

                    updateStatus(
                            context,
                            messageUri,
                            Telephony.Sms.STATUS_COMPLETE
                    );

                    Log.d(TAG,
                            "Toutes les parties SMS sont livrées.");

                } else {

                    Log.d(TAG,
                            "Partie livrée : "
                                    + (partIndex + 1)
                                    + "/"
                                    + partCount);
                }

                notifyActivity(context);
            }

        } catch (Exception e) {

            Log.e(TAG,
                    "Erreur de traitement du statut SMS.",
                    e);
        }
    }

    // --------------------------------------------------
    // SUIVI DES RAPPORTS D'ENVOI
    // --------------------------------------------------

    private SentResult registerSentPart(
            Context context,
            Uri messageUri,
            int partIndex,
            int partCount,
            boolean success
    ) {

        SharedPreferences prefs = context.getSharedPreferences(
                PREFS_NAME,
                Context.MODE_PRIVATE
        );

        String key = SENT_PREFIX + messageUri.toString();

        String saved = prefs.getString(key, "");

        Map<Integer, Boolean> sentParts = new HashMap<>();

        if (!saved.isEmpty()) {

            String[] entries = saved.split(",");

            for (String entry : entries) {

                try {
                    String[] pair = entry.split(":");

                    if (pair.length == 2) {

                        int index = Integer.parseInt(pair[0]);

                        boolean result =
                                "1".equals(pair[1]);

                        sentParts.put(index, result);
                    }

                } catch (Exception ignored) {
                }
            }
        }

        // Enregistrer le résultat de cette partie.
        sentParts.put(partIndex, success);

        StringBuilder resultText = new StringBuilder();

        for (Map.Entry<Integer, Boolean> entry :
                sentParts.entrySet()) {

            if (resultText.length() > 0) {
                resultText.append(",");
            }

            resultText.append(entry.getKey())
                    .append(":")
                    .append(entry.getValue() ? "1" : "0");
        }

        prefs.edit()
                .putString(key, resultText.toString())
                .commit();

        SentResult result = new SentResult();

        int receivedCount = sentParts.size();

        result.complete = receivedCount >= partCount;
        result.failed = false;

        for (Boolean partSuccess : sentParts.values()) {

            if (!partSuccess) {
                result.failed = true;
                break;
            }
        }

        Log.d(TAG,
                "Rapports d'envoi reçus : "
                        + receivedCount
                        + "/"
                        + partCount);

        return result;
    }

    // --------------------------------------------------
    // SUIVI DES RAPPORTS DE LIVRAISON
    // --------------------------------------------------

    private boolean registerDeliveredPart(
            Context context,
            Uri messageUri,
            int partIndex,
            int partCount
    ) {

        SharedPreferences prefs = context.getSharedPreferences(
                PREFS_NAME,
                Context.MODE_PRIVATE
        );

        String key = DELIVERY_PREFIX + messageUri.toString();

        String saved = prefs.getString(key, "");

        Set<Integer> deliveredParts = new HashSet<>();

        if (!saved.isEmpty()) {

            String[] values = saved.split(",");

            for (String value : values) {

                try {
                    deliveredParts.add(
                            Integer.parseInt(value)
                    );
                } catch (NumberFormatException ignored) {
                }
            }
        }

        // Ajouter cette partie sans compter deux fois.
        deliveredParts.add(partIndex);

        StringBuilder result = new StringBuilder();

        for (Integer index : deliveredParts) {

            if (result.length() > 0) {
                result.append(",");
            }

            result.append(index);
        }

        prefs.edit()
                .putString(key, result.toString())
                .commit();

        Log.d(TAG,
                "Parties livrées : "
                        + deliveredParts.size()
                        + "/"
                        + partCount);

        return deliveredParts.size() >= partCount;
    }

    // --------------------------------------------------
    // MISE À JOUR DU STATUT
    // --------------------------------------------------

    private void updateStatus(
            Context context,
            Uri messageUri,
            int status
    ) {

        ContentValues values = new ContentValues();

        values.put(Telephony.Sms.STATUS, status);

        int updated = context.getContentResolver().update(
                messageUri,
                values,
                null,
                null
        );

        Log.d(TAG,
                "Statut SMS mis à jour : "
                        + status
                        + " | lignes : "
                        + updated);
    }

    // --------------------------------------------------
    // LIRE LE STATUT ACTUEL
    // --------------------------------------------------

    private int getCurrentStatus(
            Context context,
            Uri uri
    ) {

        Cursor cursor = null;

        try {

            cursor = context.getContentResolver().query(
                    uri,
                    new String[]{
                            Telephony.Sms.STATUS
                    },
                    null,
                    null,
                    null
            );

            if (cursor != null && cursor.moveToFirst()) {

                if (!cursor.isNull(0)) {
                    return cursor.getInt(0);
                }
            }

        } catch (Exception e) {

            Log.e(TAG,
                    "Impossible de lire le statut actuel.",
                    e);

        } finally {

            if (cursor != null) {
                cursor.close();
            }
        }

        return Telephony.Sms.STATUS_NONE;
    }

    // --------------------------------------------------
    // RAFRAÎCHIR L'INTERFACE SMS
    // --------------------------------------------------

    private void notifyActivity(Context context) {

        Intent refresh = new Intent(
                ACTION_STATUS_UPDATED
        );

        refresh.setPackage(
                context.getPackageName()
        );

        context.sendBroadcast(refresh);
    }
}
