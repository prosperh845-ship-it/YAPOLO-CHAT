
package com.yapolo.chat;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.graphics.Color;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.content.Intent;
import android.telecom.Call;

public class CallActivity extends Activity {

    private TextView statusText;
    private TextView numberText;

    private Button answerButton;
    private Button rejectButton;
    private Button endButton;

    private Call observedCall;
    private Call.Callback callback;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private final Runnable refreshRunnable = new Runnable() {
        @Override
        public void run() {

            if (!isFinishing() && !isDestroyed()) {

                registerCallCallback();

                handler.postDelayed(this, 500);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setShowWhenLocked(true);
        setTurnScreenOn(true);

        getWindow().addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        );

        createScreen();
        registerCallCallback();
    }

    private void createScreen() {

        LinearLayout layout = new LinearLayout(this);

        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(25, 30, 25, 30);
        layout.setBackgroundColor(Color.WHITE);

        TextView title = new TextView(this);

        title.setText("YAPOLO CHAT");
        title.setTextSize(27);
        title.setTextColor(Color.rgb(22, 132, 71));
        title.setGravity(Gravity.CENTER);
        title.setTypeface(null, 1);

        layout.addView(title);

        numberText = new TextView(this);

        numberText.setTextSize(25);
        numberText.setTextColor(Color.BLACK);
        numberText.setGravity(Gravity.CENTER);
        numberText.setPadding(5, 40, 5, 15);

        layout.addView(numberText);

        statusText = new TextView(this);

        statusText.setTextSize(18);
        statusText.setTextColor(Color.rgb(23, 105, 170));
        statusText.setGravity(Gravity.CENTER);
        statusText.setPadding(5, 10, 5, 35);

        layout.addView(statusText);

        answerButton = makeButton(
                "RÉPONDRE",
                0xFF168447
        );

        rejectButton = makeButton(
                "REFUSER",
                0xFF171717
        );

        endButton = makeButton(
                "TERMINER L'APPEL",
                0xFF1769AA
        );

        answerButton.setOnClickListener(v -> {
            YapoloInCallService.answerCall();
            updateCallScreen();
        });

        rejectButton.setOnClickListener(v -> {
            YapoloInCallService.rejectCall();
            updateCallScreen();
        });

        endButton.setOnClickListener(v -> {
            YapoloInCallService.endCall();
            updateCallScreen();
        });

        layout.addView(answerButton);
        layout.addView(rejectButton);
        layout.addView(endButton);

        setContentView(layout);
    }

    private Button makeButton(String text, int color) {

        Button button = new Button(this);

        button.setText(text);
        button.setTextColor(Color.WHITE);
        button.setTextSize(16);

        button.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(color)
        );

        return button;
    }

    private void registerCallCallback() {

        Call newCall = YapoloInCallService.currentCall;

        if (observedCall == newCall) {
            updateCallScreen();
            return;
        }

        unregisterCallCallback();

        observedCall = newCall;

        if (observedCall == null) {
            updateCallScreen();
            return;
        }

        callback = new Call.Callback() {

            @Override
            public void onStateChanged(
                    Call call,
                    int state) {

                super.onStateChanged(call, state);

                runOnUiThread(() -> {

                    if (!isFinishing()) {
                        registerCallCallback();
                    }
                });
            }

            @Override
            public void onDetailsChanged(
                    Call call,
                    Call.Details details) {

                super.onDetailsChanged(call, details);

                runOnUiThread(() -> {

                    if (!isFinishing()) {
                        updateCallScreen();
                    }
                });
            }
        };

        try {

            observedCall.registerCallback(callback);

        } catch (Exception e) {

            observedCall = null;
            callback = null;
        }

        updateCallScreen();
    }

    private void unregisterCallCallback() {

        if (observedCall != null && callback != null) {

            try {
                observedCall.unregisterCallback(callback);
            } catch (Exception ignored) {
            }
        }

        observedCall = null;
        callback = null;
    }

    private void updateCallScreen() {

        if (numberText == null
                || statusText == null
                || answerButton == null) {
            return;
        }

        Call call = YapoloInCallService.currentCall;

        if (call == null) {

            numberText.setText("Aucun appel");
            statusText.setText("Aucun appel actif.");

            answerButton.setEnabled(false);
            rejectButton.setEnabled(false);
            endButton.setEnabled(false);

            return;
        }

        String number = "Numéro inconnu";

        try {

            if (call.getDetails() != null
                    && call.getDetails().getHandle() != null) {

                number = call.getDetails()
                        .getHandle()
                        .getSchemeSpecificPart();
            }

        } catch (Exception ignored) {
        }

        numberText.setText(number);

        int state = call.getState();

        if (state == Call.STATE_RINGING) {

            statusText.setText("APPEL ENTRANT");

            answerButton.setEnabled(true);
            rejectButton.setEnabled(true);
            endButton.setEnabled(false);

        } else if (state == Call.STATE_ACTIVE) {

            statusText.setText("APPEL EN COURS");

            answerButton.setEnabled(false);
            rejectButton.setEnabled(false);
            endButton.setEnabled(true);

        } else if (state == Call.STATE_DIALING
                || state == Call.STATE_CONNECTING) {

            statusText.setText(
                    "APPEL EN COURS DE CONNEXION"
            );

            answerButton.setEnabled(false);
            rejectButton.setEnabled(false);
            endButton.setEnabled(true);

        } else if (state == Call.STATE_HOLDING) {

            statusText.setText("APPEL EN ATTENTE");

            answerButton.setEnabled(false);
            rejectButton.setEnabled(false);
            endButton.setEnabled(true);

        } else if (state == Call.STATE_DISCONNECTING) {

            statusText.setText("FIN DE L'APPEL...");

            answerButton.setEnabled(false);
            rejectButton.setEnabled(false);
            endButton.setEnabled(false);

        } else if (state == Call.STATE_DISCONNECTED) {

            statusText.setText("APPEL TERMINÉ");

            answerButton.setEnabled(false);
            rejectButton.setEnabled(false);
            endButton.setEnabled(false);

        } else {

            statusText.setText("ÉTAT DE L'APPEL : " + state);

            answerButton.setEnabled(false);
            rejectButton.setEnabled(false);
            endButton.setEnabled(true);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        handler.removeCallbacks(refreshRunnable);
        handler.post(refreshRunnable);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(refreshRunnable);
        super.onPause();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);

        setIntent(intent);
        registerCallCallback();
    }

    @Override
    protected void onDestroy() {

        handler.removeCallbacks(refreshRunnable);
        unregisterCallCallback();

        super.onDestroy();
    }
}
