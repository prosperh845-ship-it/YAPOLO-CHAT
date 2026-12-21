
package com.yapolo.chat;

import android.app.Service;
import android.content.Intent;
import android.net.Uri;
import android.os.IBinder;
import android.telephony.SmsManager;
import android.text.TextUtils;
import android.util.Log;

import java.util.ArrayList;

public class RespondViaMessageService extends Service {

    private static final String TAG = "YAPOLO_SMS_REPLY";

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        try {
            if (intent == null ||
                    !Intent.ACTION_RESPOND_VIA_MESSAGE.equals(
                            intent.getAction())) {
                stopSelf(startId);
                return START_NOT_STICKY;
            }

            Uri recipientUri = intent.getData();

            if (recipientUri == null) {
                stopSelf(startId);
                return START_NOT_STICKY;
            }

            String number = recipientUri.getSchemeSpecificPart();

            CharSequence text =
                    intent.getCharSequenceExtra(Intent.EXTRA_TEXT);

            String message = text == null ? "" : text.toString();

            if (TextUtils.isEmpty(number) ||
                    TextUtils.isEmpty(message)) {
                stopSelf(startId);
                return START_NOT_STICKY;
            }

            SmsManager smsManager = SmsManager.getDefault();

            ArrayList<String> parts =
                    smsManager.divideMessage(message);

            if (parts.size() > 1) {
                smsManager.sendMultipartTextMessage(
                        number, null, parts, null, null);
            } else {
                smsManager.sendTextMessage(
                        number, null, message, null, null);
            }

        } catch (Exception e) {
            Log.e(TAG, "Erreur pendant l'envoi du SMS", e);
        }

        stopSelf(startId);
        return START_NOT_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
