
package com.yapolo.chat;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import android.util.Log;

public class SmsStatusReceiver extends BroadcastReceiver {

    private static final String TAG = "YAPOLO_SMS";

    public static final String ACTION_SENT =
            "com.yapolo.chat.SMS_SENT";

    public static final String ACTION_DELIVERED =
            "com.yapolo.chat.SMS_DELIVERED";

    public static final String ACTION_STATUS_UPDATED =
            "com.yapolo.chat.STATUS_UPDATED";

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

                if (getResultCode() == Activity.RESULT_OK) {

                    // Ne jamais remplacer STATUS_COMPLETE.
                    int currentStatus = getCurrentStatus(
                            context, messageUri
                    );

                    if (currentStatus != Telephony.Sms.STATUS_COMPLETE) {
                        ContentValues values = new ContentValues();
                        values.put(
                                Telephony.Sms.STATUS,
                                Telephony.Sms.STATUS_NONE
                        );

                        context.getContentResolver().update(
                                messageUri, values, null, null
                        );
                    }

                    Log.d(TAG, "SMS envoyé avec succès.");

                } else {

                    int currentStatus = getCurrentStatus(
                            context, messageUri
                    );

                    if (currentStatus != Telephony.Sms.STATUS_COMPLETE) {
                        ContentValues values = new ContentValues();
                        values.put(
                                Telephony.Sms.STATUS,
                                Telephony.Sms.STATUS_FAILED
                        );

                        context.getContentResolver().update(
                                messageUri, values, null, null
                        );
                    }

                    Log.e(TAG, "Échec de l'envoi SMS.");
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
                if (deliveryStatus >= 0 && deliveryStatus <= 31) {

                    ContentValues values = new ContentValues();
                    values.put(
                            Telephony.Sms.STATUS,
                            Telephony.Sms.STATUS_COMPLETE
                    );

                    int updated = context.getContentResolver().update(
                            messageUri,
                            values,
                            null,
                            null
                    );

                    Log.d(TAG,
                            "Livraison confirmée. Messages mis à jour : "
                                    + updated);

                    if (updated > 0) {
                        notifyActivity(context);
                    }

                } else {
                    Log.w(TAG,
                            "Livraison non confirmée. Statut : "
                                    + deliveryStatus);
                }
            }

        } catch (Exception e) {
            Log.e(TAG, "Erreur de traitement du statut SMS.", e);
        }
    }

    private int getCurrentStatus(Context context, Uri uri) {

        Cursor cursor = null;

        try {
            cursor = context.getContentResolver().query(
                    uri,
                    new String[]{Telephony.Sms.STATUS},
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
            Log.e(TAG, "Impossible de lire le statut actuel.", e);

        } finally {
            if (cursor != null) cursor.close();
        }

        return Telephony.Sms.STATUS_NONE;
    }

    private void notifyActivity(Context context) {

        Intent refresh = new Intent(ACTION_STATUS_UPDATED);
        refresh.setPackage(context.getPackageName());

        context.sendBroadcast(refresh);
    }
}
