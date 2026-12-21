
package com.yapolo.chat;

import android.content.BroadcastReceiver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import android.util.Log;

public class SmsReceiver extends BroadcastReceiver {

    private static final String TAG = "YAPOLO_SMS";

    @Override
    public void onReceive(Context context, Intent intent) {

        if (intent == null) {
            return;
        }

        if (!Telephony.Sms.Intents.SMS_DELIVER_ACTION
                .equals(intent.getAction())) {
            return;
        }

        try {

            SmsMessage[] messages =
                    Telephony.Sms.Intents.getMessagesFromIntent(intent);

            if (messages == null || messages.length == 0) {
                Log.e(TAG, "Aucun SMS reçu.");
                return;
            }

            StringBuilder body = new StringBuilder();

            String address = null;
            long date = System.currentTimeMillis();

            for (SmsMessage sms : messages) {

                if (sms == null) {
                    continue;
                }

                if (address == null) {
                    address = sms.getOriginatingAddress();
                    date = sms.getTimestampMillis();
                }

                String part = sms.getMessageBody();

                if (part != null) {
                    body.append(part);
                }
            }

            if (address == null || body.length() == 0) {
                Log.e(TAG, "SMS invalide ou incomplet.");
                return;
            }

            ContentValues values = new ContentValues();

            values.put(Telephony.Sms.ADDRESS, address);
            values.put(Telephony.Sms.BODY, body.toString());
            values.put(Telephony.Sms.DATE, date);
            values.put(Telephony.Sms.READ, 0);
            values.put(Telephony.Sms.SEEN, 0);
            values.put(
                    Telephony.Sms.TYPE,
                    Telephony.Sms.MESSAGE_TYPE_INBOX
            );

            Uri inboxUri =
                    Telephony.Sms.Inbox.CONTENT_URI;

            Uri result = context.getContentResolver()
                    .insert(inboxUri, values);

            if (result != null) {
                Log.d(TAG, "SMS enregistré avec succès.");
            } else {
                Log.e(TAG, "Échec de l'enregistrement SMS.");
            }

        } catch (SecurityException e) {

            Log.e(TAG,
                    "Permission SMS insuffisante.",
                    e);

        } catch (Exception e) {

            Log.e(TAG,
                    "Erreur pendant la réception SMS.",
                    e);
        }
    }
}
