
package com.yapolo.chat;

import android.content.BroadcastReceiver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import android.net.Uri;
import android.widget.Toast;

public class SmsReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {

        if (intent == null ||
                !Telephony.Sms.Intents.SMS_DELIVER_ACTION.equals(
                        intent.getAction())) {
            return;
        }

        try {
            SmsMessage[] messages =
                    Telephony.Sms.Intents.getMessagesFromIntent(intent);

            if (messages == null || messages.length == 0) {
                return;
            }

            StringBuilder body = new StringBuilder();
            String address = messages[0].getOriginatingAddress();
            long date = messages[0].getTimestampMillis();

            for (SmsMessage sms : messages) {
                if (sms != null) {
                    body.append(sms.getMessageBody());
                }
            }

            ContentValues values = new ContentValues();
            values.put(Telephony.Sms.ADDRESS, address);
            values.put(Telephony.Sms.BODY, body.toString());
            values.put(Telephony.Sms.DATE, date);
            values.put(Telephony.Sms.READ, 0);
            values.put(Telephony.Sms.SEEN, 0);
            values.put(Telephony.Sms.TYPE,
                    Telephony.Sms.MESSAGE_TYPE_INBOX);

            Uri inboxUri = Telephony.Sms.Inbox.CONTENT_URI;

            context.getContentResolver().insert(inboxUri, values);

        } catch (Exception e) {
            Toast.makeText(context,
                    "Erreur de réception SMS.",
                    Toast.LENGTH_SHORT).show();
        }
    }
}
