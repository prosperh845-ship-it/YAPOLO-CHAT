
package com.yapolo.chat;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(Color.rgb(255, 255, 255));
        getWindow().setNavigationBarColor(Color.rgb(255, 255, 255));
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        );

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(28, 30, 28, 30);
        layout.setBackgroundColor(Color.WHITE);

        TextView logo = new TextView(this);
        logo.setText("YAPOLO CHAT");
        logo.setTextSize(30);
        logo.setTypeface(null, Typeface.BOLD);
        logo.setTextColor(Color.rgb(22, 163, 74));
        logo.setGravity(Gravity.CENTER);

        TextView welcome = new TextView(this);
        welcome.setText("Welcome to YAPOLO CHAT");
        welcome.setTextSize(21);
        welcome.setTextColor(Color.BLACK);
        welcome.setGravity(Gravity.CENTER);
        welcome.setPadding(0, 35, 0, 10);

        TextView instruction = new TextView(this);
        instruction.setText("Enter your phone number to continue");
        instruction.setTextSize(15);
        instruction.setTextColor(Color.DKGRAY);
        instruction.setGravity(Gravity.CENTER);
        instruction.setPadding(0, 5, 0, 25);

        EditText phone = new EditText(this);
        phone.setHint("Phone number (e.g. 61234567)");
        phone.setInputType(3);
        phone.setSingleLine(true);
        phone.setTextSize(17);
        phone.setPadding(18, 12, 18, 12);

        Button continueButton = new Button(this);
        continueButton.setText("CONTINUE");
        continueButton.setTextColor(Color.WHITE);
        continueButton.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(
                Color.rgb(22, 163, 74)
            )
        );

        continueButton.setOnClickListener(v -> {
            String number = phone.getText().toString().trim();

            if (number.isEmpty()) {
                phone.setError("Enter your phone number");
            } else {
                Toast.makeText(
                    this,
                    "Phone number entered. SMS login will be connected next.",
                    Toast.LENGTH_LONG
                ).show();
            }
        });

        layout.addView(logo);
        layout.addView(welcome);
        layout.addView(instruction);
        layout.addView(phone,
            new LinearLayout.LayoutParams(
                -1, -2
            )
        );

        LinearLayout.LayoutParams buttonParams =
            new LinearLayout.LayoutParams(-1, -2);
        buttonParams.topMargin = 25;
        layout.addView(continueButton, buttonParams);

        setContentView(layout);
    }
}
