
package com.yapolo.chat;

import android.Manifest;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;
import android.provider.Telephony;
import android.telephony.SmsManager;
import android.text.TextUtils;
import android.util.Log;

import java.util.ArrayList;

public class RespondViaMessageService extends Service {

    private static final String TAG = "YAPOLO_SMS_REPLY";

    private static final String ACTION_RESPOND_VIA_MESSAGE =
            "android.intent.action.RESPOND_VIA_MESSAGE";

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        try {

            if (intent == null ||
                    !ACTION_RESPOND_VIA_MESSAGE.equals(intent.getAction())) {

                stopSelf(startId);
                return START_NOT_STICKY;
            }

            // Vérifier les permissions SMS.
            if (checkSelfPermission(Manifest.permission.SEND_SMS)
                    != PackageManager.PERMISSION_GRANTED) {

                Log.e(TAG, "Permission SEND_SMS manquante.");

                stopSelf(startId);
                return START_NOT_STICKY;
            }

            Uri recipientUri = intent.getData();

            if (recipientUri == null) {
                Log.e(TAG, "Numéro du destinataire manquant.");

                stopSelf(startId);
                return START_NOT_STICKY;
            }

            String number = recipientUri.getSchemeSpecificPart();

            CharSequence text =
                    intent.getCharSequenceExtra(Intent.EXTRA_TEXT);

            String message = text == null ? "" : text.toString();

            if (TextUtils.isEmpty(number) ||
                    TextUtils.isEmpty(message.trim())) {

                Log.e(TAG, "Numéro ou message vide.");

                stopSelf(startId);
                return START_NOT_STICKY;
            }

            // Diviser le message si nécessaire.
            SmsManager smsManager;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                smsManager = getSystemService(SmsManager.class);
            } else {
                smsManager = SmsManager.getDefault();
            }

            if (smsManager == null) {
                Log.e(TAG, "SmsManager indisponible.");

                stopSelf(startId);
                return START_NOT_STICKY;
            }

            ArrayList<String> parts =
                    smsManager.divideMessage(message);

            if (parts == null || parts.isEmpty()) {
                Log.e(TAG, "Impossible de diviser le message.");

                stopSelf(startId);
                return START_NOT_STICKY;
            }

            int partCount = parts.size();

            // Enregistrer le SMS dans la boîte des messages envoyés.
            ContentValues values = new ContentValues();

            values.put(Telephony.Sms.ADDRESS, number);
            values.put(Telephony.Sms.BODY, message);
            values.put(Telephony.Sms.DATE, System.currentTimeMillis());
            values.put(Telephony.Sms.READ, 1);
            values.put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_SENT);
            values.put(Telephony.Sms.STATUS, Telephony.Sms.STATUS_NONE);

            Uri messageUri = getContentResolver().insert(
                    Telephony.Sms.Sent.CONTENT_URI,
                    values
            );

            if (messageUri == null) {
                Log.e(TAG, "Impossible d'enregistrer le SMS envoyé.");

                stopSelf(startId);
                return START_NOT_STICKY;
            }

            ArrayList<PendingIntent> sentIntents =
                    new ArrayList<>();

            ArrayList<PendingIntent> deliveredIntents =
                    new ArrayList<>();

            for (int i = 0; i < partCount; i++) {

                // Rapport d'envoi.
                Intent sentIntent = new Intent(
                        this,
                        SmsStatusReceiver.class
                );

                sentIntent.setAction(
                        SmsStatusReceiver.ACTION_SENT
                );

                sentIntent.setData(messageUri);

                sentIntent.putExtra(
                        SmsStatusReceiver.EXTRA_PART_INDEX,
                        i
                );

                sentIntent.putExtra(
                        SmsStatusReceiver.EXTRA_PART_COUNT,
                        partCount
                );

                int sentFlags = PendingIntent.FLAG_UPDATE_CURRENT;

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    sentFlags |= PendingIntent.FLAG_IMMUTABLE;
                }

                PendingIntent sentPendingIntent =
                        PendingIntent.getBroadcast(
                                this,
                                7100 + i,
                                sentIntent,
                                sentFlags
                        );

                sentIntents.add(sentPendingIntent);

                // Rapport de livraison.
                Intent deliveredIntent = new Intent(
                        this,
                        SmsStatusReceiver.class
                );

                deliveredIntent.setAction(
                        SmsStatusReceiver.ACTION_DELIVERED
                );

                deliveredIntent.setData(messageUri);

                deliveredIntent.putExtra(
                        SmsStatusReceiver.EXTRA_PART_INDEX,
                        i
                );

                deliveredIntent.putExtra(
                        SmsStatusReceiver.EXTRA_PART_COUNT,
                        partCount
                );

                int deliveredFlags =
                        PendingIntent.FLAG_UPDATE_CURRENT;

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    deliveredFlags |= PendingIntent.FLAG_IMMUTABLE;
                }

                PendingIntent deliveredPendingIntent =
                        PendingIntent.getBroadcast(
                                this,
                                7200 + i,
                                deliveredIntent,
                                deliveredFlags
                        );

                deliveredIntents.add(deliveredPendingIntent);
            }

            // Envoyer le SMS.
            if (partCount > 1) {

                smsManager.sendMultipartTextMessage(
                        number,
                        null,
                        parts,
                        sentIntents,
                        deliveredIntents
                );

            } else {

                smsManager.sendTextMessage(
                        number,
                        null,
                        message,
                        sentIntents.get(0),
                        deliveredIntents.get(0)
                );
            }

            Log.d(TAG,
                    "SMS envoyé au traitement : "
                            + number
                            + " | Parties : "
                            + partCount);

        } catch (SecurityException e) {

            Log.e(TAG, "Permission SMS refusée.", e);

        } catch (Exception e) {

            Log.e(TAG, "Erreur pendant l'envoi du SMS.", e);
        }

        stopSelf(startId);
        return START_NOT_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
