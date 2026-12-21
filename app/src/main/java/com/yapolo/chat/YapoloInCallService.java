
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

    private final List<Call> activeCalls = new ArrayList<>();

    private final Map<Call, Call.Callback> callbacks =
            new HashMap<>();

    @Override
    public void onCallAdded(Call call) {
        super.onCallAdded(call);

        if (call == null) {
            return;
        }

        Log.d(TAG, "Nouvel appel détecté");

        if (!activeCalls.contains(call)) {
            activeCalls.add(call);
        }

        Call.Callback callback = new Call.Callback() {

            @Override
            public void onStateChanged(
                    Call changedCall,
                    int state) {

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

        if (call == null) {
            return;
        }

        Call.Callback callback = callbacks.remove(call);

        if (callback != null) {
            try {
                call.unregisterCallback(callback);
            } catch (Exception e) {
                Log.e(TAG, "Erreur callback", e);
            }
        }

        activeCalls.remove(call);

        selectCurrentCall();

        Log.d(TAG, "Appel terminé");
    }

    private void selectCurrentCall() {

        currentCall = null;

        // Priorité aux appels entrants
        for (Call call : activeCalls) {

            if (call.getState() == Call.STATE_RINGING) {
                currentCall = call;
                return;
            }
        }

        // Ensuite les appels encore actifs
        for (Call call : activeCalls) {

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

            Intent intent = new Intent(
                    this,
                    CallActivity.class
            );

            intent.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            );

            startActivity(intent);

        } catch (Exception e) {

            Log.e(TAG,
                    "Erreur ouverture écran d'appel",
                    e);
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

        Call call = currentCall;

        if (call != null
                && call.getState() == Call.STATE_RINGING) {

            try {
                call.answer(VideoProfile.STATE_AUDIO_ONLY);

            } catch (Exception e) {
                Log.e(TAG, "Erreur réponse appel", e);
            }
        }
    }

    public static void rejectCall() {

        Call call = currentCall;

        if (call != null
                && call.getState() == Call.STATE_RINGING) {

            try {
                call.reject(false, null);

            } catch (Exception e) {
                Log.e(TAG, "Erreur refus appel", e);
            }
        }
    }

    public static void endCall() {

        Call call = currentCall;

        if (call != null) {

            int state = call.getState();

            if (state != Call.STATE_DISCONNECTED
                    && state != Call.STATE_DISCONNECTING) {

                try {
                    call.disconnect();

                } catch (Exception e) {
                    Log.e(TAG, "Erreur fin appel", e);
                }
            }
        }
    }

    public static boolean isCallActive() {

        Call call = currentCall;

        return call != null
                && call.getState() != Call.STATE_DISCONNECTED
                && call.getState() != Call.STATE_DISCONNECTING;
    }
}
