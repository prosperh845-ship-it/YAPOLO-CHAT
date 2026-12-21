
package com.yapolo.chat;

import android.content.BroadcastReceiver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.Telephony;
import android.app.Activity;
import android.content.SharedPreferences;
import android.util.Log;

public class SmsStatusReceiver extends BroadcastReceiver {

    private static final String TAG = "YAPOLO_SMS";

    private static final String ACTION_SENT =
            "com.yapolo.chat.SMS_SENT";

    private static final String ACTION_DELIVERED =
            "com.yapolo.chat.SMS_DELIVERED";

    private static final String PREFS =
            "YAPOLO_SMS_SETTINGS";

    private static final String KEY_DELIVERY =
            "delivery_report";

    @Override
    public void onReceive(Context context, Intent intent) {

        if (intent == null) return;

        Uri messageUri = intent.getData();

        if (messageUri == null) {
            Log.e(TAG, "Message URI manquant.");
            return;
        }

        ContentValues values = new ContentValues();

        if (ACTION_SENT.equals(intent.getAction())) {

            if (getResultCode() == Activity.RESULT_OK) {

                SharedPreferences preferences =
                        context.getSharedPreferences(
                                PREFS, Context.MODE_PRIVATE);

                boolean deliveryEnabled =
                        preferences.getBoolean(
                                KEY_DELIVERY, true);

                values.put(
                        Telephony.Sms.STATUS,
                        deliveryEnabled
                                ? Telephony.Sms.STATUS_PENDING
                                : Telephony.Sms.STATUS_NONE
                );

                Log.d(TAG, "SMS envoyé.");

            } else {

                values.put(
                        Telephony.Sms.STATUS,
                        Telephony.Sms.STATUS_FAILED
                );

                Log.e(TAG, "Échec de l'envoi SMS.");
            }

        } else if (ACTION_DELIVERED.equals(intent.getAction())) {

            if (getResultCode() == Activity.RESULT_OK) {

                values.put(
                        Telephony.Sms.STATUS,
                        Telephony.Sms.STATUS_COMPLETE
                );

                Log.d(TAG, "Rapport de livraison reçu.");

            } else {
                Log.w(TAG, "Rapport de livraison non confirmé.");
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

        } catch (Exception e) {
            Log.e(TAG, "Erreur de mise à jour du statut SMS.", e);
        }
    }
}
