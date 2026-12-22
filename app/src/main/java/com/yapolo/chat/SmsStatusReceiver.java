
package com.yapolo.chat;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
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

        ContentValues values = new ContentValues();

        if (ACTION_SENT.equals(action)) {

            if (getResultCode() == Activity.RESULT_OK) {

                values.put(
                        Telephony.Sms.STATUS,
                        Telephony.Sms.STATUS_NONE
                );

                Log.d(TAG, "SMS envoyé : une coche.");

            } else {

                values.put(
                        Telephony.Sms.STATUS,
                        Telephony.Sms.STATUS_FAILED
                );

                Log.e(TAG, "Échec de l'envoi SMS.");
            }

        } else if (ACTION_DELIVERED.equals(action)) {

            byte[] pdu = intent.getByteArrayExtra("pdu");

            if (pdu == null) {
                Log.e(TAG, "Rapport de livraison sans PDU.");
                return;
            }

            try {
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

                // TP-Status de 0 à 31 :
                // livraison confirmée par le réseau.
                if (deliveryStatus >= 0 && deliveryStatus <= 31) {

                    values.put(
                            Telephony.Sms.STATUS,
                            Telephony.Sms.STATUS_COMPLETE
                    );

                    Log.d(TAG, "Livraison SMS confirmée.");

                } else {

                    // Ne jamais afficher deux coches
                    // si la livraison n'est pas confirmée.
                    Log.w(
                            TAG,
                            "Livraison non confirmée. Statut : "
                                    + deliveryStatus
                    );
                    return;
                }

            } catch (Exception e) {
                Log.e(TAG, "Erreur de lecture du rapport.", e);
                return;
            }

        } else {
            return;
        }

        try {

            int updated = context.getContentResolver().update(
                    messageUri,
                    values,
                    null,
                    null
            );

            Log.d(TAG, "Messages mis à jour : " + updated);

            if (updated > 0) {
                Intent refresh = new Intent(ACTION_STATUS_UPDATED);
                refresh.setPackage(context.getPackageName());
                context.sendBroadcast(refresh);
            }

        } catch (Exception e) {
            Log.e(TAG, "Erreur de mise à jour du statut SMS.", e);
        }
    }
}
