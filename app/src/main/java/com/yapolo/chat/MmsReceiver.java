
package com.yapolo.chat;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class MmsReceiver extends BroadcastReceiver {

    private static final String TAG = "YAPOLO_MMS";

    @Override
    public void onReceive(Context context, Intent intent) {

        if (intent == null) {
            return;
        }

        if ("android.provider.Telephony.WAP_PUSH_DELIVER"
                .equals(intent.getAction())) {

            String type = intent.getType();

            Log.d(TAG, "MMS reçu. Type: " + type);

            // Le traitement complet des MMS sera ajouté
            // dans une prochaine étape.
        }
    }
}
