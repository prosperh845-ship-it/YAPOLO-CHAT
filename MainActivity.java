package com.yapolo.chat;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private static final String PREFS = "yapolo_chat_local";
    private static final String KEY_MESSAGES = "messages";
    private LinearLayout messagesLayout;
    private EditText messageInput;
    private SharedPreferences prefs;
    private int navy = Color.rgb(15, 23, 42);
    private int purple = Color.rgb(109, 80, 220);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        buildScreen();
        loadMessages();
    }

    private void buildScreen() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(Color.rgb(245, 247, 252));

        TextView header = new TextView(this);
        header.setText("YAPOLO CHAT\\n<small>Ubutumwa bwawe, aho uri hose</small>");
        header.setTextColor(Color.WHITE);
        header.setTextSize(22);
        header.setTypeface(null, Typeface.BOLD);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(22, 20, 18, 20);
        header.setBackgroundColor(navy);
        page.addView(header, new LinearLayout.LayoutParams(-1, -2));

        TextView status = new TextView(this);
        status.setText("MODE LOCAL • Ubutumwa bubikwa muri telefone");
        status.setTextColor(Color.rgb(70, 80, 100));
        status.setTextSize(12);
        status.setPadding(16, 12, 16, 8);
        page.addView(status);

        ScrollView scroll = new ScrollView(this);
        messagesLayout = new LinearLayout(this);
        messagesLayout.setOrientation(LinearLayout.VERTICAL);
        messagesLayout.setPadding(14, 8, 14, 12);
        scroll.addView(messagesLayout);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout composer = new LinearLayout(this);
        composer.setOrientation(LinearLayout.HORIZONTAL);
        composer.setPadding(10, 10, 10, 10);
        composer.setGravity(Gravity.CENTER_VERTICAL);
        composer.setBackgroundColor(Color.WHITE);

        messageInput = new EditText(this);
        messageInput.setHint("Andika ubutumwa...");
        messageInput.setTextSize(16);
        messageInput.setSingleLine(false);
        composer.addView(messageInput, new LinearLayout.LayoutParams(0, -2, 1));

        Button send = new Button(this);
        send.setText("Rungika");
        send.setTextColor(Color.WHITE);
        send.setBackgroundTintList(android.content.res.ColorStateList.valueOf(purple));
        composer.addView(send);
        send.setOnClickListener(v -> sendLocalMessage());

        page.addView(composer);
        setContentView(page);
    }

    private void sendLocalMessage() {
        String text = messageInput.getText().toString().trim();
        if (text.isEmpty()) return;
        try {
            JSONArray data = readData();
            JSONObject item = new JSONObject();
            item.put("text", text);
            item.put("time", System.currentTimeMillis());
            data.put(item);
            prefs.edit().putString(KEY_MESSAGES, data.toString()).apply();
            addBubble(text, true);
            messageInput.setText("");
        } catch (Exception e) {
            Toast.makeText(this, "Ntivyashobotse kubika ubutumwa.", Toast.LENGTH_SHORT).show();
        }
    }

    private JSONArray readData() {
        String raw = prefs.getString(KEY_MESSAGES, "[]");
        try { return new JSONArray(raw); }
        catch (Exception e) { return new JSONArray(); }
    }

    private void loadMessages() {
        JSONArray data = readData();
        for (int i = 0; i < data.length(); i++) {
            JSONObject item = data.optJSONObject(i);
            if (item != null) addBubble(item.optString("text", ""), true);
        }
        if (data.length() == 0) {
            TextView welcome = new TextView(this);
            welcome.setText("Murakaza neza kuri YAPOLO CHAT!\\nUbu ni verisiyo ya mbere. Ubutumwa wandika bubikwa muri telefone yawe.");
            welcome.setTextColor(Color.DKGRAY);
            welcome.setTextSize(15);
            welcome.setPadding(16, 18, 16, 18);
            messagesLayout.addView(welcome);
        }
    }

    private void addBubble(String text, boolean mine) {
        TextView bubble = new TextView(this);
        bubble.setText(text);
        bubble.setTextSize(16);
        bubble.setTextColor(mine ? Color.WHITE : navy);
        bubble.setPadding(15, 11, 15, 11);
        bubble.setBackgroundTintList(null);
        bubble.setBackgroundColor(mine ? purple : Color.WHITE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            -2, -2, 0
        );
        lp.gravity = mine ? Gravity.RIGHT : Gravity.LEFT;
        lp.setMargins(0, 6, 0, 6);
        messagesLayout.addView(bubble, lp);
    }
}
