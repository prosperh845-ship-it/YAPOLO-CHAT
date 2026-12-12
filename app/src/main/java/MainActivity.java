package com.yapolo.chat;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;
import android.view.Gravity;

public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        TextView welcome = new TextView(this);
        welcome.setText("YAPOLO CHAT\nWelcome!");
        welcome.setTextSize(26);
        welcome.setGravity(Gravity.CENTER);

        setContentView(welcome);
    }
}