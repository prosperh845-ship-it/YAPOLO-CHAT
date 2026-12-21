

package com.yapolo.chat;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import android.util.Log;

import androidx.core.app.NotificationCompat;

public class SmsReceiver extends BroadcastReceiver {

    private static final String TAG = "YAPOLO_SMS";
    private static final String CHANNEL_ID = "yapolo_sms_messages";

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

            // ENREGISTRER LE SMS DANS INBOX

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

            Uri result = context.getContentResolver().insert(
                    Telephony.Sms.Inbox.CONTENT_URI,
                    values
            );

            if (result != null) {
                Log.d(TAG, "SMS enregistré avec succès.");
            } else {
                Log.e(TAG, "Échec de l'enregistrement SMS.");
            }

            // ENVOYER UNE NOTIFICATION

            showSmsNotification(
                    context,
                    address,
                    body.toString()
            );

        } catch (SecurityException e) {

            Log.e(TAG, "Permission SMS ou notification insuffisante.", e);

        } catch (Exception e) {

            Log.e(TAG, "Erreur pendant la réception SMS.", e);
        }
    }

    private void showSmsNotification(
            Context context,
            String address,
            String message
    ) {

        try {

            NotificationManager manager =
                    (NotificationManager) context.getSystemService(
                            Context.NOTIFICATION_SERVICE
                    );

            if (manager == null) {
                return;
            }

            // CREER LE CANAL DE NOTIFICATION

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

                NotificationChannel channel =
                        new NotificationChannel(
                                CHANNEL_ID,
                                "Messages YAPOLO CHAT",
                                NotificationManager.IMPORTANCE_HIGH
                        );

                channel.setDescription(
                        "Notifications des SMS reçus"
                );

                channel.enableVibration(true);
                channel.setLockscreenVisibility(
                        Notification.VISIBILITY_PRIVATE
                );

                manager.createNotificationChannel(channel);
            }

            // OUVRIR YAPOLO CHAT EN APPUYANT SUR LA NOTIFICATION

            Intent openIntent =
                    new Intent(context, SmsActivity.class);

            openIntent.setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK
                            | Intent.FLAG_ACTIVITY_CLEAR_TOP
            );

            PendingIntent pendingIntent =
                    PendingIntent.getActivity(
                            context,
                            (int) System.currentTimeMillis(),
                            openIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT
                                    | PendingIntent.FLAG_IMMUTABLE
                    );

            // CONSTRUIRE LA NOTIFICATION

            NotificationCompat.Builder builder =
                    new NotificationCompat.Builder(
                            context,
                            CHANNEL_ID
                    )
                    .setSmallIcon(android.R.drawable.sym_action_email)
                    .setContentTitle("Nouveau SMS : " + address)
                    .setContentText(message)
                    .setStyle(
                            new NotificationCompat.BigTextStyle()
                                    .bigText(message)
                    )
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                    .setAutoCancel(true)
                    .setDefaults(NotificationCompat.DEFAULT_ALL)
                    .setContentIntent(pendingIntent);

            manager.notify(
                    (int) (System.currentTimeMillis() & 0x7fffffff),
                    builder.build()
            );

            Log.d(TAG, "Notification SMS envoyée.");

        } catch (SecurityException e) {

            Log.e(TAG, "Permission de notification refusée.", e);

        } catch (Exception e) {

            Log.e(TAG, "Erreur notification SMS.", e);
        }
    }
}
