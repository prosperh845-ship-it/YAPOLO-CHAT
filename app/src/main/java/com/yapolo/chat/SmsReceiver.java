
package com.yapolo.chat;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import android.util.Log;

import androidx.core.app.NotificationCompat;

public class SmsReceiver extends BroadcastReceiver {

    private static final String TAG = "YAPOLO_SMS";

    private static final String PREFS =
            "YAPOLO_SMS_SETTINGS";

    private static final String KEY_SOUND =
            "notification_sound";

    private static final String KEY_VIBRATION =
            "notification_vibration";

    @Override
    public void onReceive(Context context, Intent intent) {

        if (intent == null) return;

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

                if (sms == null) continue;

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

            if (result == null) {
                Log.e(TAG, "Échec de l'enregistrement SMS.");
                return;
            }

            Log.d(TAG, "SMS enregistré avec succès.");

            // NOTIFICATION APRÈS ENREGISTREMENT RÉUSSI

            showSmsNotification(
                    context,
                    address,
                    body.toString()
            );

        } catch (SecurityException e) {

            Log.e(TAG, "Permission SMS insuffisante.", e);

        } catch (Exception e) {

            Log.e(TAG, "Erreur réception SMS.", e);
        }
    }

    private void showSmsNotification(
            Context context,
            String address,
            String message
    ) {

        try {

            android.content.SharedPreferences preferences =
                    context.getSharedPreferences(
                            PREFS,
                            Context.MODE_PRIVATE
                    );

            boolean soundEnabled =
                    preferences.getBoolean(KEY_SOUND, true);

            boolean vibrationEnabled =
                    preferences.getBoolean(KEY_VIBRATION, true);

            NotificationManager manager =
                    (NotificationManager) context.getSystemService(
                            Context.NOTIFICATION_SERVICE
                    );

            if (manager == null) return;

            // CANAL DE NOTIFICATION

            String channelId =
                    "yapolo_sms_sound_" + soundEnabled
                    + "_vibration_" + vibrationEnabled;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

                NotificationChannel channel =
                        new NotificationChannel(
                                channelId,
                                "Messages YAPOLO CHAT",
                                NotificationManager.IMPORTANCE_HIGH
                        );

                channel.setDescription(
                        "Notifications des SMS reçus"
                );

                channel.enableVibration(vibrationEnabled);

                if (vibrationEnabled) {
                    channel.setVibrationPattern(
                            new long[]{0, 250, 150, 250}
                    );
                }

                if (soundEnabled) {

                    AudioAttributes audioAttributes =
                            new AudioAttributes.Builder()
                                    .setUsage(
                                            AudioAttributes.USAGE_NOTIFICATION
                                    )
                                    .setContentType(
                                            AudioAttributes.CONTENT_TYPE_SONIFICATION
                                    )
                                    .build();

                    channel.setSound(
                            Settings.System.DEFAULT_NOTIFICATION_URI,
                            audioAttributes
                    );

                } else {
                    channel.setSound(null, null);
                }

                channel.setLockscreenVisibility(
                        Notification.VISIBILITY_PRIVATE
                );

                manager.createNotificationChannel(channel);
            }

            // OUVRIR SMS ACTIVITY

            Intent openIntent =
                    new Intent(context, SmsActivity.class);

            openIntent.setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK
                            | Intent.FLAG_ACTIVITY_CLEAR_TOP
            );

            PendingIntent pendingIntent =
                    PendingIntent.getActivity(
                            context,
                            1001,
                            openIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT
                                    | PendingIntent.FLAG_IMMUTABLE
                    );

            // CONSTRUIRE NOTIFICATION

            NotificationCompat.Builder builder =
                    new NotificationCompat.Builder(
                            context,
                            channelId
                    );

            builder.setSmallIcon(
                    android.R.drawable.sym_action_email
            );

            builder.setContentTitle(
                    "Nouveau SMS : " + address
            );

            builder.setContentText(message);

            builder.setStyle(
                    new NotificationCompat.BigTextStyle()
                            .bigText(message)
            );

            builder.setPriority(
                    NotificationCompat.PRIORITY_HIGH
            );

            builder.setCategory(
                    NotificationCompat.CATEGORY_MESSAGE
            );

            builder.setAutoCancel(true);
            builder.setContentIntent(pendingIntent);

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {

                if (soundEnabled) {
                    builder.setSound(
                            Settings.System.DEFAULT_NOTIFICATION_URI
                    );
                } else {
                    builder.setSound(null);
                }

                if (vibrationEnabled) {
                    builder.setVibrate(
                            new long[]{0, 250, 150, 250}
                    );
                } else {
                    builder.setVibrate(new long[]{0});
                }

            }

            int notificationId =
                    (int) (System.currentTimeMillis() & 0x7fffffff);

            manager.notify(
                    notificationId,
                    builder.build()
            );

            Log.d(TAG, "Notification SMS envoyée.");

        } catch (SecurityException e) {

            Log.e(TAG, "Permission notification insuffisante.", e);

        } catch (Exception e) {

            Log.e(TAG, "Erreur notification SMS.", e);
        }
    }
}
