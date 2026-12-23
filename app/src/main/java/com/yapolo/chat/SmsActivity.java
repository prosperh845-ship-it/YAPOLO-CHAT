package com.yapolo.chat;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.Manifest;
import android.database.Cursor;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.PixelFormat;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Telephony;
import android.provider.ContactsContract;
import android.telephony.SmsManager;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Set;

public class SmsActivity extends Activity {

    private LinearLayout mainLayout;
    private LinearLayout messagesLayout;
    private LinearLayout composerLayout;
    private LinearLayout toolbar;
    private ScrollView scrollView;
    private TextView subtitle;
    private EditText messageInput;
    private EditText searchInput;

    private static final int SMS_PERMISSION_CODE = 100;

    private String currentNumber = null;
    private boolean conversationOpen = false;
    private boolean selectionMode = false;
    private boolean conversationSelectionMode = false;

    private SharedPreferences preferences;
    private boolean statusReceiverRegistered = false;

    private final Set<Long> selectedMessages = new HashSet<>();
    private final Set<String> selectedConversations = new HashSet<>();

    private static final String PREFS = "YAPOLO_SMS_SETTINGS";

    private static final String KEY_DELIVERY = "delivery_report";
    private static final String KEY_SENT_REPORT = "sent_report";
    private static final String KEY_SOUND = "notification_sound";
    private static final String KEY_VIBRATION = "notification_vibration";
    private static final String KEY_SENT_COLOR = "sent_bubble_color";
    private static final String KEY_RECEIVED_COLOR = "received_bubble_color";
    private static final String KEY_TEXT_SIZE = "message_text_size";
    private static final String KEY_CHAT_BG = "chat_background_";
    private static final String KEY_DARK_MODE = "dark_mode";

    private static final int DEFAULT_SENT_COLOR = 0xFFD8F1DF;
    private static final int DEFAULT_RECEIVED_COLOR = 0xFFECECEC;
    private static final int DEFAULT_CHAT_BG = Color.WHITE;

    private final BroadcastReceiver statusUpdateReceiver =
            new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent != null &&
                    SmsStatusReceiver.ACTION_STATUS_UPDATED.equals(
                            intent.getAction())) {
                refreshConversationPreservingDraft();
            }
        }
    };

    private static class Conversation {
        String number;
        String body;
        long date;
        int type;

        Conversation(String number, String body, long date, int type) {
            this.number = number;
            this.body = body;
            this.date = date;
            this.type = type;
        }
    }

    private static class BubbleDrawable extends Drawable {

        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final boolean sent;

        BubbleDrawable(int color, boolean sent) {
            this.sent = sent;
            paint.setColor(color);
            paint.setStyle(Paint.Style.FILL);
        }

        @Override
        public void draw(Canvas canvas) {
            RectF bounds = new RectF(getBounds());

            float tailWidth = 12f;
            float radius = 22f;

            RectF bubble;

            if (sent) {
                bubble = new RectF(
                        bounds.left,
                        bounds.top,
                        bounds.right - tailWidth,
                        bounds.bottom - tailWidth
                );
            } else {
                bubble = new RectF(
                        bounds.left + tailWidth,
                        bounds.top,
                        bounds.right,
                        bounds.bottom - tailWidth
                );
            }

            canvas.drawRoundRect(bubble, radius, radius, paint);

            Path tail = new Path();

            if (sent) {
                tail.moveTo(
                        bounds.right - tailWidth - 20f,
                        bounds.bottom - tailWidth
                );
                tail.lineTo(bounds.right, bounds.bottom);
                tail.lineTo(
                        bounds.right - tailWidth - 30f,
                        bounds.bottom - tailWidth
                );
            } else {
                tail.moveTo(
                        bounds.left + tailWidth + 20f,
                        bounds.bottom - tailWidth
                );
                tail.lineTo(bounds.left, bounds.bottom);
                tail.lineTo(
                        bounds.left + tailWidth + 30f,
                        bounds.bottom - tailWidth
                );
            }

            tail.close();
            canvas.drawPath(tail, paint);
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
            invalidateSelf();
        }

        @Override
        public void setColorFilter(
                android.graphics.ColorFilter filter) {
            paint.setColorFilter(filter);
            invalidateSelf();
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    // ---------------- THEME ----------------

    private boolean isDarkMode() {
        return preferences.getBoolean(KEY_DARK_MODE, false);
    }

    private int pageColor() {
        return isDarkMode() ? 0xFF121212 : Color.WHITE;
    }

    private int panelColor() {
        return isDarkMode() ? 0xFF202020 : 0xFFF7F9F7;
    }

    private int primaryTextColor() {
        return isDarkMode() ? Color.WHITE : 0xFF171717;
    }

    private int secondaryTextColor() {
        return isDarkMode() ? 0xFFCCCCCC : 0xFF555555;
    }

    private int inputColor() {
        return isDarkMode() ? 0xFF303030 : 0xFFF0F2F0;
    }

    private int adaptColor(int color) {
        if (!isDarkMode()) return color;

        if (color == Color.WHITE ||
                color == 0xFFF7F9F7 ||
                color == 0xFFECECEC) {
            return 0xFF303030;
        }

        return color;
    }

    // ---------------- ACTIVITY ----------------

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        preferences = getSharedPreferences(PREFS, MODE_PRIVATE);

        createInterface();
        requestSmsPermissions();
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (!statusReceiverRegistered) {
            IntentFilter filter = new IntentFilter(
                    SmsStatusReceiver.ACTION_STATUS_UPDATED
            );

            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(
                        statusUpdateReceiver,
                        filter,
                        Context.RECEIVER_NOT_EXPORTED
                );
            } else {
                registerReceiver(statusUpdateReceiver, filter);
            }

            statusReceiverRegistered = true;
        }

        if (conversationOpen && currentNumber != null) {
            refreshConversationPreservingDraft();
        }
    }

    @Override
    protected void onPause() {
        if (statusReceiverRegistered) {
            unregisterReceiver(statusUpdateReceiver);
            statusReceiverRegistered = false;
        }

        super.onPause();
    }

    private void requestSmsPermissions() {
        ArrayList<String> missing = new ArrayList<>();

        if (checkSelfPermission(Manifest.permission.READ_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            missing.add(Manifest.permission.READ_SMS);
        }

        if (checkSelfPermission(Manifest.permission.SEND_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            missing.add(Manifest.permission.SEND_SMS);
        }

        if (checkSelfPermission(Manifest.permission.READ_CONTACTS)
                != PackageManager.PERMISSION_GRANTED) {
            missing.add(Manifest.permission.READ_CONTACTS);
        }

        if (!missing.isEmpty()) {
            requestPermissions(
                    missing.toArray(new String[0]),
                    SMS_PERMISSION_CODE
            );
        } else {
            loadMessages();
        }
    }

    // ---------------- BASIC UI ----------------

    private GradientDrawable roundedBackground(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        return drawable;
    }

    private TextView makeText(
            String value, int size, int color, boolean bold) {

        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);

        if (bold) {
            text.setTypeface(null, Typeface.BOLD);
        }

        return text;
    }

    private Button makeButton(String label, int color) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextColor(Color.WHITE);
        button.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(color)
        );
        return button;
    }

    private void createInterface() {
        mainLayout = new LinearLayout(this);
        mainLayout.setOrientation(LinearLayout.VERTICAL);
        mainLayout.setPadding(12, 8, 12, 8);
        mainLayout.setBackgroundColor(pageColor());

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(8, 10, 8, 10);
        header.setBackground(roundedBackground(0xFF168447, 18));

        TextView title = makeText(
                "YAPOLO CHAT", 22, Color.WHITE, true
        );

        header.addView(title,
                new LinearLayout.LayoutParams(0, -2, 1));

        Button settings = new Button(this);
        settings.setText("⚙");
        settings.setTextSize(22);
        settings.setTextColor(Color.WHITE);
        settings.setBackgroundColor(Color.TRANSPARENT);
        settings.setOnClickListener(v -> showSmsSettings());

        header.addView(settings);
        mainLayout.addView(header);

        // YAPOLO NET BUTTON
        Button netButton = new Button(this);
        netButton.setText("🌐  YAPOLO NET  ›");
        netButton.setTextSize(15);
        netButton.setTextColor(Color.WHITE);
        netButton.setTypeface(null, Typeface.BOLD);
        netButton.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(0xFF1769AA)
        );

        LinearLayout.LayoutParams netParams =
                new LinearLayout.LayoutParams(-1, -2);
        netParams.setMargins(0, 8, 0, 4);

        mainLayout.addView(netButton, netParams);

        netButton.setOnClickListener(v -> openYapoloNet());

        subtitle = makeText(
                "DISCUSSIONS", 19, 0xFF1769AA, true
        );
        subtitle.setPadding(8, 10, 8, 8);
        mainLayout.addView(subtitle);

        toolbar = new LinearLayout(this);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        mainLayout.addView(toolbar);

        // SEARCH
        searchInput = new EditText(this);
        searchInput.setSingleLine(true);
        searchInput.setTextSize(14);
        searchInput.setHint("Rechercher une conversation...");
        searchInput.setPadding(14, 5, 14, 5);
        searchInput.setTextColor(primaryTextColor());
        searchInput.setHintTextColor(secondaryTextColor());
        searchInput.setBackground(
                roundedBackground(inputColor(), 25)
        );

        LinearLayout.LayoutParams searchParams =
                new LinearLayout.LayoutParams(-1, -2);
        searchParams.setMargins(0, 5, 0, 8);

        mainLayout.addView(searchInput, searchParams);

        searchInput.addTextChangedListener(
                new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {
                if (!conversationOpen &&
                        !conversationSelectionMode) {
                    loadMessagesFiltered(s.toString());
                }
            }

            @Override
            public void afterTextChanged(
                    android.text.Editable s) {}
        });

        scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);

        messagesLayout = new LinearLayout(this);
        messagesLayout.setOrientation(LinearLayout.VERTICAL);

        float density = getResources().getDisplayMetrics().density;
        int sidePadding = (int) (12 * density);

        messagesLayout.setPadding(
                sidePadding,
                (int) (5 * density),
                sidePadding,
                (int) (10 * density)
        );

        messagesLayout.setBackgroundColor(pageColor());
        scrollView.addView(messagesLayout);

        mainLayout.addView(
                scrollView,
                new LinearLayout.LayoutParams(-1, 0, 1)
        );

        composerLayout = new LinearLayout(this);
        composerLayout.setOrientation(LinearLayout.VERTICAL);
        composerLayout.setPadding(5, 5, 5, 5);
        composerLayout.setVisibility(View.GONE);
        mainLayout.addView(composerLayout);

        setContentView(mainLayout);
        updateToolbar();
    }

    private void openYapoloNet() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra("EXTRA_OPEN_NET", true);
        startActivity(intent);
    }

    // ---------------- TOOLBAR ----------------

    private void updateToolbar() {
        if (toolbar == null) return;

        toolbar.removeAllViews();

        if (selectionMode) {
            Button delete = makeButton(
                    "Supprimer (" + selectedMessages.size() + ")",
                    0xFFC62828
            );

            delete.setOnClickListener(v -> confirmDelete());

            toolbar.addView(delete,
                    new LinearLayout.LayoutParams(0, -2, 1));

            Button cancel = new Button(this);
            cancel.setText("Annuler");
            cancel.setOnClickListener(v -> clearSelection());
            toolbar.addView(cancel);

        } else if (conversationSelectionMode) {
            Button delete = makeButton(
                    "Supprimer (" + selectedConversations.size() + ")",
                    0xFFC62828
            );

            delete.setOnClickListener(v -> confirmDeleteConversations());

            toolbar.addView(delete,
                    new LinearLayout.LayoutParams(0, -2, 1));

            Button cancel = new Button(this);
            cancel.setText("Annuler");
            cancel.setOnClickListener(v -> clearConversationSelection());
            toolbar.addView(cancel);

        } else if (!conversationOpen) {
            Button newMessage = makeButton(
                    "+ Nouveau message", 0xFF168447
            );

            newMessage.setOnClickListener(v -> showNewMessageDialog());

            toolbar.addView(newMessage,
                    new LinearLayout.LayoutParams(0, -2, 1));

            Button refresh = new Button(this);
            refresh.setText("↻");
            refresh.setTextSize(20);
            refresh.setOnClickListener(v -> loadMessages());
            toolbar.addView(refresh);

        } else {
            Button back = new Button(this);
            back.setText("← Discussions");
            back.setOnClickListener(v -> loadMessages());

            toolbar.addView(back,
                    new LinearLayout.LayoutParams(0, -2, 1));

            Button call = new Button(this);
            call.setText("☎");
            call.setTextSize(21);
            call.setTextColor(0xFF168447);
            call.setBackgroundColor(Color.TRANSPARENT);
            call.setOnClickListener(v -> callCurrentContact());

            toolbar.addView(call);
        }
    }

    // ---------------- PHONE CALL ----------------

    private void callCurrentContact() {
        if (currentNumber == null || currentNumber.trim().isEmpty()) {
            return;
        }

        try {
            Intent intent = new Intent(
                    Intent.ACTION_DIAL,
                    Uri.fromParts("tel", currentNumber, null)
            );
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this,
                    "Impossible d'ouvrir le téléphone.",
                    Toast.LENGTH_SHORT).show();
        }
    }

    // ---------------- NUMBER / CONTACT ----------------

    private String normalizeNumber(String number) {
        if (number == null) return "";

        String digits = number.replaceAll("[^0-9]", "");

        if (digits.startsWith("00257")) {
            digits = digits.substring(5);
        } else if (digits.startsWith("257") &&
                digits.length() == 11) {
            digits = digits.substring(3);
        }

        return digits;
    }

    private String getContactName(String number) {
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS)
                != PackageManager.PERMISSION_GRANTED) {
            return number;
        }

        Cursor cursor = null;

        try {
            Uri uri = Uri.withAppendedPath(
                    ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                    Uri.encode(number)
            );

            cursor = getContentResolver().query(
                    uri,
                    new String[]{
                            ContactsContract.PhoneLookup.DISPLAY_NAME
                    },
                    null, null, null
            );

            if (cursor != null && cursor.moveToFirst()) {
                String name = cursor.getString(0);

                if (name != null && !name.trim().isEmpty()) {
                    return name;
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (cursor != null) cursor.close();
        }

        Cursor phones = null;

        try {
            phones = getContentResolver().query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    new String[]{
                            ContactsContract.CommonDataKinds.Phone.NUMBER,
                            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
                    },
                    null, null, null
            );

            String wanted = normalizeNumber(number);

            if (phones != null) {
                while (phones.moveToNext()) {
                    String savedNumber = phones.getString(0);
                    String savedName = phones.getString(1);

                    if (normalizeNumber(savedNumber).equals(wanted)
                            && savedName != null) {
                        return savedName;
                    }
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (phones != null) phones.close();
        }

        return number;
    }

    // ---------------- CONVERSATION LIST ----------------

    private void loadMessages() {
        String query = searchInput == null
                ? "" : searchInput.getText().toString();

        loadMessagesFiltered(query);
    }

    private void loadMessagesFiltered(String search) {
        if (checkSelfPermission(Manifest.permission.READ_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        conversationOpen = false;
        currentNumber = null;
        selectionMode = false;
        selectedMessages.clear();

        if (searchInput != null) {
            searchInput.setVisibility(View.VISIBLE);
        }

        subtitle.setText("DISCUSSIONS");
        composerLayout.setVisibility(View.GONE);
        messageInput = null;

        messagesLayout.setBackgroundColor(pageColor());
        messagesLayout.removeAllViews();

        updateToolbar();

        Cursor cursor = null;

        LinkedHashMap<String, Conversation> conversations =
                new LinkedHashMap<>();

        try {
            cursor = getContentResolver().query(
                    Telephony.Sms.CONTENT_URI,
                    new String[]{
                            Telephony.Sms.ADDRESS,
                            Telephony.Sms.BODY,
                            Telephony.Sms.DATE,
                            Telephony.Sms.TYPE
                    },
                    null, null, Telephony.Sms.DATE + " DESC"
            );

            if (cursor == null) {
                addMessageText("Impossible de lire les messages.");
                return;
            }

            while (cursor.moveToNext()) {
                String number = cursor.getString(0);
                String body = cursor.getString(1);
                long date = cursor.getLong(2);
                int type = cursor.getInt(3);

                if (number == null || number.trim().isEmpty()) {
                    continue;
                }

                String key = normalizeNumber(number);
                if (key.isEmpty()) continue;

                if (!conversations.containsKey(key)) {
                    conversations.put(
                            key,
                            new Conversation(number, body, date, type)
                    );
                }
            }

            String term = search == null
                    ? "" : search.trim().toLowerCase(Locale.ROOT);

            int shown = 0;

            for (Conversation conversation : conversations.values()) {
                String name = getContactName(conversation.number);

                boolean matches = term.isEmpty()
                        || name.toLowerCase(Locale.ROOT).contains(term)
                        || conversation.number.toLowerCase(Locale.ROOT)
                                .contains(term)
                        || (conversation.body != null &&
                                conversation.body.toLowerCase(
                                        Locale.ROOT).contains(term));

                if (matches) {
                    addConversationCard(conversation);
                    shown++;
                }
            }

            if (shown == 0) {
                addMessageText(term.isEmpty()
                        ? "Aucune conversation SMS."
                        : "Aucun résultat trouvé.");
            }

        } catch (Exception e) {
            addMessageText("Erreur de lecture des messages.");
        } finally {
            if (cursor != null) cursor.close();
        }
    }

    private void addConversationCard(Conversation conversation) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(10, 12, 10, 12);
        card.setBackground(
                roundedBackground(panelColor(), 18)
        );

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(-1, -2);

        cardParams.setMargins(0, 4, 0, 5);
        card.setLayoutParams(cardParams);

        String key = normalizeNumber(conversation.number);
        String contactName = getContactName(conversation.number);

        String avatarText = contactName.trim().isEmpty()
                ? "?"
                : contactName.substring(0, 1)
                        .toUpperCase(Locale.getDefault());

        TextView avatar = makeText(
                avatarText, 20, Color.WHITE, true
        );

        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(
                roundedBackground(0xFF168447, 100)
        );

        LinearLayout.LayoutParams avatarParams =
                new LinearLayout.LayoutParams(48, 48);

        avatarParams.setMargins(0, 0, 12, 0);
        card.addView(avatar, avatarParams);

        LinearLayout details = new LinearLayout(this);
        details.setOrientation(LinearLayout.VERTICAL);

        TextView name = makeText(
                contactName, 17, 0xFF1769AA, true
        );

        TextView body = makeText(
                conversation.body == null ? "" : conversation.body,
                14, secondaryTextColor(), false
        );

        body.setMaxLines(1);

        details.addView(name);
        details.addView(body);

        card.addView(details,
                new LinearLayout.LayoutParams(0, -2, 1));

        TextView date = makeText(
                formatShortDate(conversation.date),
                11, secondaryTextColor(), false
        );

        card.addView(date);

        if (selectedConversations.contains(key)) {
            card.setBackground(
                    roundedBackground(0xFFFFE082, 18)
            );
        }

        card.setOnClickListener(v -> {
            if (conversationSelectionMode) {
                toggleConversationSelection(key);
            } else {
                showConversation(conversation.number);
            }
        });

        card.setOnLongClickListener(v -> {
            if (!conversationSelectionMode) {
                conversationSelectionMode = true;
            }

            toggleConversationSelection(key);
            return true;
        });

        messagesLayout.addView(card);
    }

    // ---------------- SELECT / DELETE CONVERSATIONS ----------------

    private void toggleConversationSelection(String key) {
        if (selectedConversations.contains(key)) {
            selectedConversations.remove(key);
        } else {
            selectedConversations.add(key);
        }

        if (selectedConversations.isEmpty()) {
            conversationSelectionMode = false;
        }

        updateToolbar();
        loadConversationCardsAgain();
    }

    private void loadConversationCardsAgain() {
        if (searchInput != null) {
            loadMessagesFiltered(
                    searchInput.getText().toString()
            );
        }
    }

    private void clearConversationSelection() {
        selectedConversations.clear();
        conversationSelectionMode = false;
        updateToolbar();
        loadMessages();
    }

    private void confirmDeleteConversations() {
        if (selectedConversations.isEmpty()) return;

        new AlertDialog.Builder(this)
                .setTitle("Supprimer les discussions")
                .setMessage(
                        "Voulez-vous supprimer " +
                        selectedConversations.size() +
                        " discussion(s) et tous leurs SMS ?"
                )
                .setPositiveButton("SUPPRIMER",
                        (dialog, which) -> deleteSelectedConversations())
                .setNegativeButton("ANNULER", null)
                .show();
    }

    private void deleteSelectedConversations() {
        int deleted = 0;

        Cursor cursor = null;
        ArrayList<Long> ids = new ArrayList<>();

        try {
            cursor = getContentResolver().query(
                    Telephony.Sms.CONTENT_URI,
                    new String[]{
                            Telephony.Sms._ID,
                            Telephony.Sms.ADDRESS
                    },
                    null, null, null
            );

            if (cursor != null) {
                while (cursor.moveToNext()) {
                    long id = cursor.getLong(0);
                    String address = cursor.getString(1);

                    if (address != null &&
                            selectedConversations.contains(
                                    normalizeNumber(address))) {
                        ids.add(id);
                    }
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (cursor != null) cursor.close();
        }

        for (Long id : ids) {
            try {
                deleted += getContentResolver().delete(
                        Telephony.Sms.CONTENT_URI,
                        Telephony.Sms._ID + "=?",
                        new String[]{String.valueOf(id)}
                );
            } catch (Exception ignored) {
            }
        }

        selectedConversations.clear();
        conversationSelectionMode = false;

        Toast.makeText(
                this,
                deleted + " message(s) supprimé(s).",
                Toast.LENGTH_SHORT
        ).show();

        loadMessages();
    }

    // ---------------- OPEN CONVERSATION ----------------

    private int getConversationBackground(String number) {
        String key = KEY_CHAT_BG + normalizeNumber(number);
        int color = preferences.getInt(key, DEFAULT_CHAT_BG);
        return adaptColor(color);
    }

    private void showConversation(String number) {
        conversationOpen = true;
        currentNumber = number;

        clearSelection();
        clearConversationSelection();

        subtitle.setText(getContactName(number));

        if (searchInput != null) {
            searchInput.setVisibility(View.GONE);
        }

        messagesLayout.setBackgroundColor(
                getConversationBackground(number)
        );

        messagesLayout.removeAllViews();
        composerLayout.setVisibility(View.VISIBLE);

        updateToolbar();

        Cursor cursor = null;

        try {
            cursor = getContentResolver().query(
                    Telephony.Sms.CONTENT_URI,
                    new String[]{
                            Telephony.Sms._ID,
                            Telephony.Sms.ADDRESS,
                            Telephony.Sms.BODY,
                            Telephony.Sms.DATE,
                            Telephony.Sms.TYPE,
                            Telephony.Sms.STATUS
                    },
                    null, null, Telephony.Sms.DATE + " ASC"
            );

            if (cursor != null) {
                String wanted = normalizeNumber(number);

                while (cursor.moveToNext()) {
                    String address = cursor.getString(1);

                    if (!normalizeNumber(address).equals(wanted)) {
                        continue;
                    }

                    long id = cursor.getLong(0);
                    String body = cursor.getString(2);
                    long date = cursor.getLong(3);
                    int type = cursor.getInt(4);

                    int status = Telephony.Sms.STATUS_NONE;

                    if (!cursor.isNull(5)) {
                        status = cursor.getInt(5);
                    }

                    addChatBubble(id, body, date, type, status);
                }
            }
        } catch (Exception e) {
            addMessageText("Erreur de conversation.");
        } finally {
            if (cursor != null) cursor.close();
        }

        createComposer(number);

        scrollView.post(() ->
                scrollView.fullScroll(View.FOCUS_DOWN));
    }

    private void createComposer(String number) {
        composerLayout.removeAllViews();

        LinearLayout line = new LinearLayout(this);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setGravity(Gravity.CENTER_VERTICAL);

        messageInput = new EditText(this);
        messageInput.setHint("Écrire votre message...");
        messageInput.setTextSize(15);
        messageInput.setMinLines(1);
        messageInput.setMaxLines(4);
        messageInput.setPadding(12, 8, 12, 8);
        messageInput.setTextColor(primaryTextColor());
        messageInput.setHintTextColor(secondaryTextColor());

        messageInput.setBackground(
                roundedBackground(inputColor(), 30)
        );

        line.addView(messageInput,
                new LinearLayout.LayoutParams(0, -2, 1));

        Button send = new Button(this);
        send.setText("➤");
        send.setTextSize(20);
        send.setTextColor(Color.WHITE);
        send.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(0xFF168447)
        );

        send.setOnClickListener(v -> {
            String message = messageInput.getText().toString().trim();

            if (!message.isEmpty()) {
                sendSms(number, message);
                messageInput.setText("");
            }
        });

        line.addView(send);
        composerLayout.addView(line);
    }

    // ---------------- CHAT BUBBLES ----------------

    private void addChatBubble(
            long id,
            String body,
            long date,
            int type,
            int status) {

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);

        boolean sent = type == Telephony.Sms.MESSAGE_TYPE_SENT;
        row.setGravity(sent ? Gravity.RIGHT : Gravity.LEFT);

        int textSize = preferences.getInt(KEY_TEXT_SIZE, 16);

        int bubbleColor = preferences.getInt(
                sent ? KEY_SENT_COLOR : KEY_RECEIVED_COLOR,
                sent ? DEFAULT_SENT_COLOR : DEFAULT_RECEIVED_COLOR
        );

        if (isDarkMode()) {
            bubbleColor = sent ? 0xFF245B3B : 0xFF303030;
        }

        TextView bubble = makeText(
                body == null ? "" : body,
                textSize,
                isDarkMode() ? Color.WHITE : 0xFF171717,
                false
        );

        float density = getResources()
                .getDisplayMetrics().density;

        int screenWidth = getResources()
                .getDisplayMetrics().widthPixels;

        bubble.setMaxWidth((int) (screenWidth * 0.75f));
        bubble.setMinWidth(0);
        bubble.setHorizontallyScrolling(false);
        bubble.setSingleLine(false);

        bubble.setPadding(
                (int) (12 * density),
                (int) (8 * density),
                (int) (18 * density),
                (int) (15 * density)
        );

        bubble.setBackground(
                new BubbleDrawable(bubbleColor, sent)
        );

        String statusText = "";

        boolean showSentReport =
                preferences.getBoolean(KEY_SENT_REPORT, true);

        if (sent && showSentReport) {
            if (status == Telephony.Sms.STATUS_FAILED) {
                statusText = " • Échec";
            } else if (status == Telephony.Sms.STATUS_COMPLETE) {
                statusText = " • ✓✓";
            } else {
                statusText = " • ✓";
            }
        }

        TextView info = makeText(
                formatShortDate(date) + statusText,
                11,
                secondaryTextColor(),
                false
        );

        if (sent &&
                status == Telephony.Sms.STATUS_COMPLETE &&
                showSentReport) {
            info.setTextColor(0xFF2196F3);
        }

        info.setGravity(sent ? Gravity.RIGHT : Gravity.LEFT);

        if (selectedMessages.contains(id)) {
            bubble.setBackground(
                    roundedBackground(0xFFFFE082, 22)
            );
        }

        bubble.setOnLongClickListener(v -> {
            showMessageOptions(id, body, sent);
            return true;
        });

        bubble.setOnClickListener(v -> {
            if (selectionMode) {
                toggleSelection(id);
            }
        });

        row.addView(bubble);
        row.addView(info);

        LinearLayout.LayoutParams rowParams =
                new LinearLayout.LayoutParams(-1, -2);

        rowParams.setMargins(0, 4, 0, 4);
        row.setLayoutParams(rowParams);

        messagesLayout.addView(row);
    }

    // ---------------- MESSAGE OPTIONS ----------------

    private void showMessageOptions(
            long id, String body, boolean sent) {

        String[] options = {
                "Copier",
                "Répondre",
                "Utiliser comme nouveau message",
                "Sélectionner",
                "Supprimer"
        };

        new AlertDialog.Builder(this)
                .setTitle("Options du message")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        copyMessage(body);
                    } else if (which == 1) {
                        replyToMessage();
                    } else if (which == 2) {
                        editMessage(body);
                    } else if (which == 3) {
                        selectionMode = true;
                        toggleSelection(id);
                    } else if (which == 4) {
                        selectedMessages.clear();
                        selectedMessages.add(id);
                        selectionMode = true;
                        confirmDelete();
                    }
                })
                .show();
    }

    private void copyMessage(String body) {
        ClipboardManager clipboard =
                (ClipboardManager) getSystemService(
                        Context.CLIPBOARD_SERVICE
                );

        if (clipboard != null) {
            clipboard.setPrimaryClip(
                    ClipData.newPlainText(
                            "SMS", body == null ? "" : body
                    )
            );

            Toast.makeText(
                    this, "Message copié.", Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void replyToMessage() {
        if (messageInput == null) return;

        messageInput.requestFocus();

        InputMethodManager keyboard =
                (InputMethodManager) getSystemService(
                        Context.INPUT_METHOD_SERVICE
                );

        if (keyboard != null) {
            keyboard.showSoftInput(
                    messageInput,
                    InputMethodManager.SHOW_IMPLICIT
            );
        }
    }

    private void editMessage(String body) {
        if (messageInput == null) return;

        messageInput.setText(body == null ? "" : body);
        messageInput.setSelection(messageInput.length());
        messageInput.requestFocus();

        Toast.makeText(
                this,
                "Modifiez le texte puis envoyez-le.",
                Toast.LENGTH_LONG
        ).show();

        replyToMessage();
    }

    // ---------------- MESSAGE SELECTION ----------------

    private void toggleSelection(long id) {
        if (selectedMessages.contains(id)) {
            selectedMessages.remove(id);
        } else {
            selectedMessages.add(id);
        }

        if (selectedMessages.isEmpty()) {
            selectionMode = false;
        }

        updateToolbar();

        if (conversationOpen && currentNumber != null) {
            showConversationPreservingSelection();
        }
    }

    private void showConversationPreservingSelection() {
        String number = currentNumber;

        if (number == null) return;

        messagesLayout.removeAllViews();
        messagesLayout.setBackgroundColor(
                getConversationBackground(number)
        );

        Cursor cursor = null;

        try {
            cursor = getContentResolver().query(
                    Telephony.Sms.CONTENT_URI,
                    new String[]{
                            Telephony.Sms._ID,
                            Telephony.Sms.ADDRESS,
                            Telephony.Sms.BODY,
                            Telephony.Sms.DATE,
                            Telephony.Sms.TYPE,
                            Telephony.Sms.STATUS
                    },
                    null, null, Telephony.Sms.DATE + " ASC"
            );

            if (cursor != null) {
                String wanted = normalizeNumber(number);

                while (cursor.moveToNext()) {
                    String address = cursor.getString(1);

                    if (!normalizeNumber(address).equals(wanted)) {
                        continue;
                    }

                    long id = cursor.getLong(0);
                    String body = cursor.getString(2);
                    long date = cursor.getLong(3);
                    int type = cursor.getInt(4);

                    int status = Telephony.Sms.STATUS_NONE;

                    if (!cursor.isNull(5)) {
                        status = cursor.getInt(5);
                    }

                    addChatBubble(id, body, date, type, status);
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (cursor != null) cursor.close();
        }

        createComposer(number);
    }

    private void clearSelection() {
        selectedMessages.clear();
        selectionMode = false;

        if (toolbar != null) {
            updateToolbar();
        }
    }

    private void confirmDelete() {
        if (selectedMessages.isEmpty()) return;

        new AlertDialog.Builder(this)
                .setTitle("Supprimer les messages")
                .setMessage(
                        "Voulez-vous supprimer " +
                        selectedMessages.size() +
                        " message(s) ?"
                )
                .setPositiveButton(
                        "SUPPRIMER",
                        (dialog, which) -> deleteSelectedMessages()
                )
                .setNegativeButton("ANNULER", null)
                .show();
    }

    private void deleteSelectedMessages() {
        int deleted = 0;

        for (Long id : new HashSet<>(selectedMessages)) {
            try {
                deleted += getContentResolver().delete(
                        Telephony.Sms.CONTENT_URI,
                        Telephony.Sms._ID + "=?",
                        new String[]{String.valueOf(id)}
                );
            } catch (Exception ignored) {
            }
        }

        clearSelection();

        Toast.makeText(
                this,
                deleted + " message(s) supprimé(s).",
                Toast.LENGTH_SHORT
        ).show();

        if (conversationOpen && currentNumber != null) {
            showConversation(currentNumber);
        } else {
            loadMessages();
        }
    }

    // ---------------- NEW MESSAGE ----------------

    private void showNewMessageDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(20, 10, 20, 10);

        EditText number = new EditText(this);
        number.setHint("Numéro du destinataire");
        number.setInputType(
                android.text.InputType.TYPE_CLASS_PHONE
        );

        layout.addView(number);

        new AlertDialog.Builder(this)
                .setTitle("NOUVEAU SMS")
                .setView(layout)
                .setPositiveButton("CONTINUER", (dialog, which) -> {
                    String recipient =
                            number.getText().toString().trim();

                    if (!recipient.isEmpty()) {
                        showConversation(recipient);
                    } else {
                        Toast.makeText(
                                this,
                                "Entrez un numéro valide.",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                })
                .setNegativeButton("ANNULER", null)
                .show();
    }

    // ---------------- SEND SMS ----------------

    private PendingIntent createStatusPendingIntent(
            String action,
            Uri messageUri,
            int requestCode,
            int partIndex,
            int partCount) {

        Intent intent = new Intent(this, SmsStatusReceiver.class);
        intent.setAction(action);
        intent.setData(messageUri);

        // Identifie la partie du SMS multipart.
        intent.putExtra(
                SmsStatusReceiver.EXTRA_PART_INDEX,
                partIndex
        );

        // Nombre total de parties du SMS.
        intent.putExtra(
                SmsStatusReceiver.EXTRA_PART_COUNT,
                partCount
        );

        return PendingIntent.getBroadcast(
                this,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT |
                        PendingIntent.FLAG_IMMUTABLE
        );
    }

    private void sendSms(String number, String message) {
        if (number.isEmpty() || message.isEmpty()) {
            Toast.makeText(
                    this,
                    "Veuillez remplir le numéro et le message.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        if (checkSelfPermission(Manifest.permission.SEND_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                    new String[]{Manifest.permission.SEND_SMS},
                    SMS_PERMISSION_CODE
            );
            return;
        }

        Uri sentUri = null;

        try {
            boolean deliveryEnabled =
                    preferences.getBoolean(KEY_DELIVERY, true);

            ContentValues values = new ContentValues();

            values.put(Telephony.Sms.ADDRESS, number);
            values.put(Telephony.Sms.BODY, message);
            values.put(Telephony.Sms.DATE, System.currentTimeMillis());
            values.put(Telephony.Sms.READ, 1);
            values.put(
                    Telephony.Sms.TYPE,
                    Telephony.Sms.MESSAGE_TYPE_SENT
            );
            values.put(
                    Telephony.Sms.STATUS,
                    Telephony.Sms.STATUS_NONE
            );

            sentUri = getContentResolver().insert(
                    Telephony.Sms.Sent.CONTENT_URI,
                    values
            );

            if (sentUri == null) {
                Toast.makeText(
                        this,
                        "Impossible d'enregistrer le SMS. Vérifiez que YAPOLO CHAT est l'application SMS par défaut.",
                        Toast.LENGTH_LONG
                ).show();
                return;
            }

            int requestCode = (int) (
                    System.currentTimeMillis() & 0x7fffffff
            );

            SmsManager smsManager = SmsManager.getDefault();

            ArrayList<String> parts =
                    smsManager.divideMessage(message);

            int partCount = parts.size();

            ArrayList<PendingIntent> sentIntents =
                    new ArrayList<>();

            ArrayList<PendingIntent> deliveryIntents =
                    new ArrayList<>();

            for (int i = 0; i < partCount; i++) {

                // Rapport d'envoi pour chaque partie.
                PendingIntent sentPending = createStatusPendingIntent(
                        SmsStatusReceiver.ACTION_SENT,
                        sentUri,
                        requestCode + i,
                        i,
                        partCount
                );

                sentIntents.add(sentPending);

                // Rapport de livraison pour chaque partie.
                PendingIntent deliveryPending = null;

                if (deliveryEnabled) {
                    deliveryPending = createStatusPendingIntent(
                            SmsStatusReceiver.ACTION_DELIVERED,
                            sentUri,
                            requestCode + 1000 + i,
                            i,
                            partCount
                    );
                }

                deliveryIntents.add(deliveryPending);
            }

            if (partCount > 1) {
                smsManager.sendMultipartTextMessage(
                        number,
                        null,
                        parts,
                        sentIntents,
                        deliveryEnabled ? deliveryIntents : null
                );
            } else {
                smsManager.sendTextMessage(
                        number,
                        null,
                        message,
                        sentIntents.get(0),
                        deliveryEnabled ? deliveryIntents.get(0) : null
                );
            }

            Toast.makeText(
                    this,
                    "SMS en cours d'envoi...",
                    Toast.LENGTH_SHORT
            ).show();

            showConversation(number);

        } catch (Exception e) {
            if (sentUri != null) {
                try {
                    ContentValues failed = new ContentValues();
                    failed.put(
                            Telephony.Sms.STATUS,
                            Telephony.Sms.STATUS_FAILED
                    );

                    getContentResolver().update(
                            sentUri, failed, null, null
                    );
                } catch (Exception ignored) {
                }
            }

            Toast.makeText(
                    this,
                    "Erreur d'envoi : " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    // ---------------- SETTINGS ----------------

    private void showSmsSettings() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(20, 15, 20, 10);

        CheckBox sentReport = new CheckBox(this);
        sentReport.setText("Afficher le rapport d'envoi");
        sentReport.setChecked(
                preferences.getBoolean(KEY_SENT_REPORT, true)
        );

        CheckBox deliveryReport = new CheckBox(this);
        deliveryReport.setText("Rapport de livraison");
        deliveryReport.setChecked(
                preferences.getBoolean(KEY_DELIVERY, true)
        );

        CheckBox notificationSound = new CheckBox(this);
        notificationSound.setText("Son des notifications");
        notificationSound.setChecked(
                preferences.getBoolean(KEY_SOUND, true)
        );

        CheckBox notificationVibration = new CheckBox(this);
        notificationVibration.setText("Vibration des notifications");
        notificationVibration.setChecked(
                preferences.getBoolean(KEY_VIBRATION, true)
        );

        Button appearance = new Button(this);
        appearance.setText("PERSONNALISER L'APPARENCE");
        appearance.setOnClickListener(
                v -> showAppearanceSettings()
        );

        layout.addView(sentReport);
        layout.addView(deliveryReport);
        layout.addView(notificationSound);
        layout.addView(notificationVibration);
        layout.addView(appearance);

        new AlertDialog.Builder(this)
                .setTitle("PARAMÈTRES SMS")
                .setView(layout)
                .setPositiveButton("ENREGISTRER", (dialog, which) -> {
                    preferences.edit()
                            .putBoolean(
                                    KEY_SENT_REPORT,
                                    sentReport.isChecked()
                            )
                            .putBoolean(
                                    KEY_DELIVERY,
                                    deliveryReport.isChecked()
                            )
                            .putBoolean(
                                    KEY_SOUND,
                                    notificationSound.isChecked()
                            )
                            .putBoolean(
                                    KEY_VIBRATION,
                                    notificationVibration.isChecked()
                            )
                            .apply();

                    if (conversationOpen && currentNumber != null) {
                        showConversation(currentNumber);
                    }

                    Toast.makeText(
                            this,
                            "Paramètres enregistrés.",
                            Toast.LENGTH_SHORT
                    ).show();
                })
                .setNegativeButton("ANNULER", null)
                .show();
    }

    // ---------------- APPEARANCE ----------------

    private void showAppearanceSettings() {
        String[] options = {
                "Mode sombre / Mode clair",
                "Changer le fond de cette conversation",
                "Couleur des messages envoyés",
                "Couleur des messages reçus",
                "Taille du texte",
                "Réinitialiser les couleurs"
        };

        new AlertDialog.Builder(this)
                .setTitle("APPARENCE DES MESSAGES")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        showDarkModeSetting();
                    } else if (which == 1) {
                        showConversationBackgrounds();
                    } else if (which == 2) {
                        showBubbleColorPicker(true);
                    } else if (which == 3) {
                        showBubbleColorPicker(false);
                    } else if (which == 4) {
                        showTextSizePicker();
                    } else if (which == 5) {
                        resetAppearance();
                    }
                })
                .show();
    }

    private void showDarkModeSetting() {
        CheckBox dark = new CheckBox(this);
        dark.setText("Activer le mode sombre");
        dark.setPadding(20, 15, 20, 15);
        dark.setChecked(isDarkMode());

        new AlertDialog.Builder(this)
                .setTitle("MODE D'AFFICHAGE")
                .setView(dark)
                .setPositiveButton("ENREGISTRER", (dialog, which) -> {
                    preferences.edit()
                            .putBoolean(
                                    KEY_DARK_MODE,
                                    dark.isChecked()
                            )
                            .apply();

                    refreshTheme();

                    Toast.makeText(
                            this,
                            dark.isChecked()
                                    ? "Mode sombre activé."
                                    : "Mode clair activé.",
                            Toast.LENGTH_SHORT
                    ).show();
                })
                .setNegativeButton("ANNULER", null)
                .show();
    }

    private void refreshTheme() {
        mainLayout.setBackgroundColor(pageColor());
        messagesLayout.setBackgroundColor(pageColor());

        if (conversationOpen && currentNumber != null) {
            showConversation(currentNumber);
        } else {
            loadMessages();
        }
    }

    private void showConversationBackgrounds() {
        if (!conversationOpen || currentNumber == null) {
            Toast.makeText(
                    this,
                    "Ouvrez d'abord une conversation.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        String[] names = {
                "Blanc",
                "Vert clair",
                "Bleu clair",
                "Crème",
                "Gris clair",
                "Noir doux"
        };

        int[] colors = {
                Color.WHITE,
                0xFFE8F5E9,
                0xFFE3F2FD,
                0xFFFFF8E1,
                0xFFECEFF1,
                0xFF263238
        };

        new AlertDialog.Builder(this)
                .setTitle("Fond de conversation")
                .setItems(names, (dialog, which) -> {
                    String key = KEY_CHAT_BG +
                            normalizeNumber(currentNumber);

                    preferences.edit()
                            .putInt(key, colors[which])
                            .apply();

                    messagesLayout.setBackgroundColor(
                            getConversationBackground(currentNumber)
                    );
                })
                .setNeutralButton(
                        "Réinitialiser",
                        (dialog, which) -> {
                            String key = KEY_CHAT_BG +
                                    normalizeNumber(currentNumber);

                            preferences.edit().remove(key).apply();

                            messagesLayout.setBackgroundColor(
                                    getConversationBackground(currentNumber)
                            );
                        }
                )
                .show();
    }

    private void showBubbleColorPicker(boolean sent) {
        String[] names = {
                "Vert",
                "Bleu",
                "Blanc",
                "Jaune clair",
                "Rose clair",
                "Gris"
        };

        int[] colors = {
                0xFFD8F1DF,
                0xFFDCEBFA,
                0xFFFFFFFF,
                0xFFFFF3CD,
                0xFFFCE4EC,
                0xFFECECEC
        };

        new AlertDialog.Builder(this)
                .setTitle(
                        sent
                                ? "Couleur des messages envoyés"
                                : "Couleur des messages reçus"
                )
                .setItems(names, (dialog, which) -> {
                    String key = sent
                            ? KEY_SENT_COLOR
                            : KEY_RECEIVED_COLOR;

                    preferences.edit()
                            .putInt(key, colors[which])
                            .apply();

                    if (conversationOpen && currentNumber != null) {
                        showConversation(currentNumber);
                    }

                    Toast.makeText(
                            this,
                            "Couleur modifiée.",
                            Toast.LENGTH_SHORT
                    ).show();
                })
                .show();
    }

    private void showTextSizePicker() {
        String[] sizes = {
                "Petit",
                "Normal",
                "Grand",
                "Très grand"
        };

        int[] values = {14, 16, 18, 20};

        new AlertDialog.Builder(this)
                .setTitle("Taille du texte")
                .setItems(sizes, (dialog, which) -> {
                    preferences.edit()
                            .putInt(KEY_TEXT_SIZE, values[which])
                            .apply();

                    if (conversationOpen && currentNumber != null) {
                        showConversation(currentNumber);
                    }

                    Toast.makeText(
                            this,
                            "Taille du texte modifiée.",
                            Toast.LENGTH_SHORT
                    ).show();
                })
                .show();
    }

    private void resetAppearance() {
        SharedPreferences.Editor editor = preferences.edit();

        editor.remove(KEY_SENT_COLOR);
        editor.remove(KEY_RECEIVED_COLOR);
        editor.remove(KEY_TEXT_SIZE);

        if (currentNumber != null) {
            editor.remove(
                    KEY_CHAT_BG + normalizeNumber(currentNumber)
            );
        }

        editor.apply();

        if (conversationOpen && currentNumber != null) {
            showConversation(currentNumber);
        }

        Toast.makeText(
                this,
                "Apparence réinitialisée.",
                Toast.LENGTH_SHORT
        ).show();
    }

    // ---------------- UTILITIES ----------------

    private void refreshConversationPreservingDraft() {
        if (!conversationOpen || currentNumber == null) {
            return;
        }

        String draft = "";

        if (messageInput != null) {
            draft = messageInput.getText().toString();
        }

        showConversationPreservingSelection();

        if (messageInput != null) {
            messageInput.setText(draft);
            messageInput.setSelection(messageInput.length());
        }

        if (scrollView != null) {
            scrollView.post(() ->
                    scrollView.fullScroll(View.FOCUS_DOWN));
        }
    }

    private String formatShortDate(long date) {
        SimpleDateFormat format;

        if (android.text.format.DateUtils.isToday(date)) {
            format = new SimpleDateFormat(
                    "HH:mm",
                    Locale.getDefault()
            );
        } else {
            format = new SimpleDateFormat(
                    "dd/MM HH:mm",
                    Locale.getDefault()
            );
        }

        return format.format(new Date(date));
    }

    private void addMessageText(String text) {
        TextView view = makeText(
                text, 16, primaryTextColor(), false
        );

        view.setPadding(10, 20, 10, 20);
        messagesLayout.addView(view);
    }

    @Override
    public void onBackPressed() {
        if (selectionMode) {
            clearSelection();

            if (conversationOpen && currentNumber != null) {
                showConversation(currentNumber);
            } else {
                loadMessages();
            }

        } else if (conversationSelectionMode) {
            clearConversationSelection();

        } else if (conversationOpen) {
            loadMessages();

        } else {
            super.onBackPressed();
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults
        );

        if (requestCode == SMS_PERMISSION_CODE) {
            boolean smsGranted =
                    checkSelfPermission(Manifest.permission.READ_SMS)
                            == PackageManager.PERMISSION_GRANTED
                    && checkSelfPermission(Manifest.permission.SEND_SMS)
                            == PackageManager.PERMISSION_GRANTED;

            if (smsGranted) {
                loadMessages();
            } else {
                Toast.makeText(
                        this,
                        "Les autorisations SMS sont nécessaires.",
                        Toast.LENGTH_LONG
                ).show();
            }
        }
    }
}