
package com.yapolo.chat;

import android.telecom.Call;
import android.telecom.InCallService;
import android.content.Intent;
import android.util.Log;

public class YapoloInCallService extends InCallService {

    private static final String TAG = "YapoloInCallService";

    public static Call currentCall;

    @Override
    public void onCallAdded(Call call) {
        super.onCallAdded(call);

        currentCall = call;

        Log.d(TAG, "Nouvel appel détecté");

        try {
            Intent intent = new Intent(this, CallActivity.class);
            intent.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            );

            startActivity(intent);

        } catch (Exception e) {
            Log.e(TAG, "Impossible d'ouvrir l'écran d'appel", e);
        }

        call.registerCallback(callCallback);
    }

    @Override
    public void onCallRemoved(Call call) {
        super.onCallRemoved(call);

        call.unregisterCallback(callCallback);

        if (currentCall == call) {
            currentCall = null;
        }

        Log.d(TAG, "Appel terminé");
    }

    private final Call.Callback callCallback = new Call.Callback() {

        @Override
        public void onStateChanged(Call call, int state) {
            super.onStateChanged(call, state);

            currentCall = call;

            Log.d(TAG, "État de l'appel : " + state);
        }
    };

    public static void answerCall() {
        if (currentCall != null) {
            currentCall.answer(
                    android.telecom.VideoProfile.STATE_AUDIO_ONLY
            );
        }
    }

    public static void rejectCall() {
        if (currentCall != null) {
            currentCall.reject(false, null);
        }
    }

    public static void endCall() {
        if (currentCall != null) {
            currentCall.disconnect();
        }
    }

    public static boolean isCallActive() {
        return currentCall != null &&
                currentCall.getState() != Call.STATE_DISCONNECTED;
    }
}
