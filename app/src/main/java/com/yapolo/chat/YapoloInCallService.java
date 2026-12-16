
package com.yapolo.chat;

import android.telecom.Call;
import android.telecom.InCallService;
import android.telecom.VideoProfile;
import android.content.Intent;
import android.util.Log;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class YapoloInCallService extends InCallService {

    private static final String TAG = "YapoloInCallService";

    public static Call currentCall;

    private final Map<Call, Call.Callback> callbacks =
            new HashMap<>();

    @Override
    public void onCallAdded(Call call) {
        super.onCallAdded(call);

        if (call == null) return;

        Log.d(TAG, "Nouvel appel détecté");

        Call.Callback callback = new Call.Callback() {
            @Override
            public void onStateChanged(Call changedCall, int state) {
                super.onStateChanged(changedCall, state);
                selectCurrentCall();
                Log.d(TAG, "État appel : " + state);
            }

            @Override
            public void onDetailsChanged(
                    Call changedCall,
                    Call.Details details) {
                super.onDetailsChanged(changedCall, details);
                selectCurrentCall();
            }
        };

        callbacks.put(call, callback);
        call.registerCallback(callback);

        selectCurrentCall();
        openCallScreen();
    }

    @Override
    public void onCallRemoved(Call call) {
        super.onCallRemoved(call);

        Call.Callback callback = callbacks.remove(call);

        if (callback != null) {
            try {
                call.unregisterCallback(callback);
            } catch (Exception e) {
                Log.e(TAG, "Erreur callback", e);
            }
        }

        selectCurrentCall();

        Log.d(TAG, "Appel terminé");
    }

    private void selectCurrentCall() {

        List<Call> calls = new ArrayList<>(getCalls());

        currentCall = null;

        for (Call call : calls) {
            if (call.getState() == Call.STATE_RINGING) {
                currentCall = call;
                return;
            }
        }

        for (Call call : calls) {
            int state = call.getState();

            if (state != Call.STATE_DISCONNECTED
                    && state != Call.STATE_DISCONNECTING) {
                currentCall = call;
                return;
            }
        }
    }

    private void openCallScreen() {
        try {
            Intent intent = new Intent(this, CallActivity.class);

            intent.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            );

            startActivity(intent);

        } catch (Exception e) {
            Log.e(TAG, "Erreur ouverture écran d'appel", e);
        }
    }

    @Override
    public void onBringToForeground(boolean showDialpad) {
        super.onBringToForeground(showDialpad);

        selectCurrentCall();

        if (currentCall != null) {
            openCallScreen();
        }
    }

    public static void answerCall() {
        if (currentCall != null
                && currentCall.getState() == Call.STATE_RINGING) {
            currentCall.answer(VideoProfile.STATE_AUDIO_ONLY);
        }
    }

    public static void rejectCall() {
        if (currentCall != null
                && currentCall.getState() == Call.STATE_RINGING) {
            currentCall.reject(false, null);
        }
    }

    public static void endCall() {
        if (currentCall != null) {
            int state = currentCall.getState();

            if (state != Call.STATE_DISCONNECTED
                    && state != Call.STATE_DISCONNECTING) {
                currentCall.disconnect();
            }
        }
    }

    public static boolean isCallActive() {
        return currentCall != null
                && currentCall.getState() != Call.STATE_DISCONNECTED
                && currentCall.getState() != Call.STATE_DISCONNECTING;
    }
}
