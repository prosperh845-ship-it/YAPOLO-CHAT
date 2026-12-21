
package com.yapolo.chat;

import android.app.Activity;
import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.CallLog;
import android.provider.ContactsContract;
import android.view.Gravity;
import android.widget.*;

import java.util.ArrayList;

public class DialerActivity extends Activity {

    private LinearLayout root;
    private EditText numberInput;
    private LinearLayout content;

    private static final int REQUEST_CALL_PHONE = 201;
    private static final int REQUEST_CONTACTS = 202;
    private static final int REQUEST_CALL_LOG = 203;

    private String pendingCallNumber = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        createInterface();
    }

    private void createInterface() {

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(14, 14, 14, 14);
        root.setBackgroundColor(0xFFFFFFFF);

        TextView title = new TextView(this);
        title.setText("YAPOLO CHAT - APPEL");
        title.setTextSize(23);
        title.setTextColor(0xFF168447);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(null, 1);
        title.setPadding(5, 15, 5, 20);
        root.addView(title);

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);

        Button keypadTab = createButton("CLAVIER");
        Button contactsTab = createButton("CONTACTS");
        Button recentTab = createButton("RÉCENTS");

        tabs.addView(keypadTab,
                new LinearLayout.LayoutParams(0, -2, 1));

        tabs.addView(contactsTab,
                new LinearLayout.LayoutParams(0, -2, 1));

        tabs.addView(recentTab,
                new LinearLayout.LayoutParams(0, -2, 1));

        root.addView(tabs);

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(content);

        root.addView(scroll,
                new LinearLayout.LayoutParams(-1, 0, 1));

        Button back = createButton("RETOUR À YAPOLO SIM");
        back.setOnClickListener(v -> finish());
        root.addView(back);

        setContentView(root);

        keypadTab.setOnClickListener(v -> showKeypad());
        contactsTab.setOnClickListener(v -> showContacts());
        recentTab.setOnClickListener(v -> showRecentCalls());

        showKeypad();
    }

    private Button createButton(String text) {

        Button button = new Button(this);
        button.setText(text);
        button.setTextColor(0xFFFFFFFF);
        button.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(0xFF168447));

        return button;
    }

    private void showKeypad() {

        content.removeAllViews();

        numberInput = new EditText(this);
        numberInput.setHint("Numéro de téléphone");
        numberInput.setTextSize(22);
        numberInput.setInputType(3);
        numberInput.setSingleLine(true);

        content.addView(numberInput);

        String[][] keys = {
                {"1", "2", "3"},
                {"4", "5", "6"},
                {"7", "8", "9"},
                {"*", "0", "#"}
        };

        for (String[] row : keys) {

            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);

            for (String key : row) {

                Button button = new Button(this);
                button.setText(key);
                button.setTextSize(23);
                button.setTextColor(0xFF171717);

                line.addView(button,
                        new LinearLayout.LayoutParams(0, 65, 1));

                button.setOnClickListener(v ->
                        numberInput.append(key));
            }

            content.addView(line);
        }

        Button delete = createButton("EFFACER");

        delete.setOnClickListener(v -> {

            String value = numberInput.getText().toString();

            if (!value.isEmpty()) {
                numberInput.setText(
                        value.substring(0, value.length() - 1));
            }
        });

        content.addView(delete);

        Button call = createButton("APPELER");
        call.setTextSize(19);

        call.setOnClickListener(v ->
                makeCall(numberInput.getText().toString().trim()));

        content.addView(call);
    }

    private void makeCall(String number) {

        if (number.isEmpty()) {

            Toast.makeText(this,
                    "Entrez un numéro.",
                    Toast.LENGTH_SHORT).show();

            return;
        }

        if (checkSelfPermission(Manifest.permission.CALL_PHONE)
                != PackageManager.PERMISSION_GRANTED) {

            pendingCallNumber = number;

            requestPermissions(
                    new String[]{Manifest.permission.CALL_PHONE},
                    REQUEST_CALL_PHONE);

            return;
        }

        startSimCall(number);
    }

    private void startSimCall(String number) {

        try {

            Intent intent = new Intent(
                    Intent.ACTION_CALL,
                    Uri.fromParts("tel", number, null));

            startActivity(intent);

        } catch (Exception e) {

            Toast.makeText(this,
                    "Impossible de lancer l'appel.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void showContacts() {

        content.removeAllViews();

        TextView heading = new TextView(this);
        heading.setText("MES CONTACTS");
        heading.setTextSize(19);
        heading.setTextColor(0xFF1769AA);
        heading.setPadding(5, 15, 5, 15);

        content.addView(heading);

        if (checkSelfPermission(Manifest.permission.READ_CONTACTS)
                != PackageManager.PERMISSION_GRANTED) {

            addText("Autorisez l'accès aux contacts du téléphone.");

            requestPermissions(
                    new String[]{Manifest.permission.READ_CONTACTS},
                    REQUEST_CONTACTS);

            return;
        }

        Cursor cursor = null;

        try {

            cursor = getContentResolver().query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    new String[]{
                            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                            ContactsContract.CommonDataKinds.Phone.NUMBER
                    },
                    null,
                    null,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME);

            if (cursor == null || cursor.getCount() == 0) {
                addText("Aucun contact trouvé.");
                return;
            }

            while (cursor.moveToNext()) {

                String name = cursor.getString(0);
                String phone = cursor.getString(1);

                Button contact = new Button(this);

                contact.setText(
                        (name == null ? "Contact" : name)
                                + "\n" + phone);

                contact.setTextColor(0xFF171717);
                contact.setGravity(
                        Gravity.START | Gravity.CENTER_VERTICAL);

                contact.setOnClickListener(v -> {

                    showKeypad();
                    numberInput.setText(phone);

                });

                content.addView(contact);
            }

        } catch (Exception e) {

            addText("Erreur de lecture des contacts.");

        } finally {

            if (cursor != null) {
                cursor.close();
            }
        }
    }

    private void showRecentCalls() {

        content.removeAllViews();

        TextView heading = new TextView(this);
        heading.setText("APPELS RÉCENTS");
        heading.setTextSize(19);
        heading.setTextColor(0xFF1769AA);
        heading.setPadding(5, 15, 5, 15);

        content.addView(heading);

        if (checkSelfPermission(Manifest.permission.READ_CALL_LOG)
                != PackageManager.PERMISSION_GRANTED) {

            addText("Autorisez l'accès à l'historique des appels.");

            requestPermissions(
                    new String[]{Manifest.permission.READ_CALL_LOG},
                    REQUEST_CALL_LOG);

            return;
        }

        Cursor cursor = null;

        try {

            cursor = getContentResolver().query(
                    CallLog.Calls.CONTENT_URI,
                    new String[]{
                            CallLog.Calls.CACHED_NAME,
                            CallLog.Calls.NUMBER,
                            CallLog.Calls.TYPE
                    },
                    null,
                    null,
                    CallLog.Calls.DATE + " DESC");

            if (cursor == null || cursor.getCount() == 0) {
                addText("Aucun appel récent.");
                return;
            }

            int count = 0;

            while (cursor.moveToNext() && count < 100) {

                String name = cursor.getString(0);
                String phone = cursor.getString(1);
                int type = cursor.getInt(2);

                String direction;

                if (type == CallLog.Calls.INCOMING_TYPE) {
                    direction = "Appel entrant";
                } else if (type == CallLog.Calls.OUTGOING_TYPE) {
                    direction = "Appel sortant";
                } else if (type == CallLog.Calls.MISSED_TYPE) {
                    direction = "Appel manqué";
                } else {
                    direction = "Autre appel";
                }

                Button item = new Button(this);

                item.setText(
                        direction + "\n"
                                + (name == null ? "" : name + "\n")
                                + (phone == null ? "" : phone));

                item.setTextColor(0xFF171717);
                item.setGravity(
                        Gravity.START | Gravity.CENTER_VERTICAL);

                item.setOnClickListener(v -> {

                    showKeypad();
                    numberInput.setText(phone == null ? "" : phone);

                });

                content.addView(item);
                count++;
            }

        } catch (Exception e) {

            addText("Erreur de lecture des appels.");

        } finally {

            if (cursor != null) {
                cursor.close();
            }
        }
    }

    private void addText(String text) {

        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(16);
        view.setTextColor(0xFF171717);
        view.setPadding(10, 15, 10, 15);

        content.addView(view);
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode, permissions, grantResults);

        boolean granted = grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED;

        if (requestCode == REQUEST_CALL_PHONE) {

            if (granted && !pendingCallNumber.isEmpty()) {

                String number = pendingCallNumber;
                pendingCallNumber = "";

                startSimCall(number);

            } else {

                pendingCallNumber = "";

                Toast.makeText(this,
                        "Autorisation d'appel refusée.",
                        Toast.LENGTH_SHORT).show();
            }

        } else if (requestCode == REQUEST_CONTACTS) {

            if (granted) {
                showContacts();
            } else {
                addText("Accès aux contacts refusé.");
            }

        } else if (requestCode == REQUEST_CALL_LOG) {

            if (granted) {
                showRecentCalls();
            } else {
                addText("Accès à l'historique refusé.");
            }
        }
    }
}
