
package com.yapolo.chat;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.telecom.Call;
import android.telecom.PhoneAccountHandle;
import android.telecom.TelecomManager;
import android.content.Context;

public class CallActivity extends Activity {

    private TextView statusText;
    private TextView numberText;
    private Button answerButton;
    private Button rejectButton;
    private Button endButton;

    private Call.Callback callback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        createScreen();
        updateCallScreen();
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

        answerButton = makeButton("RÉPONDRE", 0xFF168447);
        rejectButton = makeButton("REFUSER", 0xFF171717);
        endButton = makeButton("TERMINER L'APPEL", 0xFF1769AA);

        answerButton.setOnClickListener(v ->
                YapoloInCallService.answerCall());

        rejectButton.setOnClickListener(v ->
                YapoloInCallService.rejectCall());

        endButton.setOnClickListener(v ->
                YapoloInCallService.endCall());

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
                android.content.res.ColorStateList.valueOf(color));
        return button;
    }

    private void updateCallScreen() {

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
            if (call.getDetails() != null &&
                    call.getDetails().getHandle() != null) {
                number = call.getDetails().getHandle()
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

        } else if (state == Call.STATE_DIALING ||
                state == Call.STATE_CONNECTING) {
            statusText.setText("APPEL EN COURS DE CONNEXION");
            answerButton.setEnabled(false);
            rejectButton.setEnabled(false);
            endButton.setEnabled(true);

        } else {
            statusText.setText("ÉTAT DE L'APPEL : " + state);
            answerButton.setEnabled(false);
            rejectButton.setEnabled(false);
            endButton.setEnabled(true);
        }
    }

    private void registerCallCallback() {

        Call call = YapoloInCallService.currentCall;

        if (call == null) return;

        callback = new Call.Callback() {
            @Override
            public void onStateChanged(Call call, int state) {
                runOnUiThread(() -> updateCallScreen());
            }
        };

        call.registerCallback(callback);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateCallScreen();
    }

    @Override
    protected void onDestroy() {
        Call call = YapoloInCallService.currentCall;

        if (call != null && callback != null) {
            call.unregisterCallback(callback);
        }

        super.onDestroy();
    }
}
