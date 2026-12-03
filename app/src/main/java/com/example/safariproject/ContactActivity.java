package com.example.safariproject;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.safariproject.data.OpeningHours;

import java.util.Calendar;

/**
 * מסך צור קשר: פרטי הספארי, שעות הפתיחה (מתוך OpeningHours) וטופס פנייה.
 * הטופס נשלח במייל לכתובת שב-contact_email (strings.xml).
 * אם הכתובת ריקה - ההודעה נשלחת דרך "שיתוף" (וואטסאפ, מייל וכו').
 */
public class ContactActivity extends AppCompatActivity {
    private static final int[] SUBJECTS = {
            R.string.contact_subjects_general, R.string.contact_subjects_tickets,
            R.string.contact_subjects_groups, R.string.contact_subjects_birthdays,
            R.string.contact_subjects_access, R.string.contact_subjects_feedback,
            R.string.contact_subjects_other
    };

    private EditText etName, etEmail, etMessage;
    private Spinner spSubject;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_contact);
        View header = findViewById(R.id.header);
        int headerTop = header.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, 0, bars.right, bars.bottom);
            header.setPadding(header.getPaddingLeft(), headerTop + bars.top, header.getPaddingRight(), header.getPaddingBottom());
            return insets;
        });

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // פרטי קשר
        LinearLayout info = findViewById(R.id.contactInfo);
        String phone = getString(R.string.contact_phone);
        addRow(info, getString(R.string.contact_phone_label), phone + "\n" + getString(R.string.contact_phone_service),
                R.string.contact_action_call, () -> open(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone))));
        addRow(info, getString(R.string.contact_navigation_label), getString(R.string.contact_navigation_value),
                R.string.contact_action_navigate, this::navigateToSafari);
        addRow(info, getString(R.string.contact_fax_label), getString(R.string.contact_fax), 0, null);
        addRow(info, getString(R.string.contact_address_label), getString(R.string.contact_address), 0, null);

        // שעות פתיחה: החודש הנוכחי + טבלה של כל החודשים
        int month = Calendar.getInstance().get(Calendar.MONTH);
        ((TextView) findViewById(R.id.tvHoursTitle)).setText(getString(R.string.hours_title, OpeningHours.MONTHS[month]));
        ((TextView) findViewById(R.id.tvHoursToday)).setText(hoursText(month));
        TextView tvAll = findViewById(R.id.tvHoursAll);
        StringBuilder all = new StringBuilder();
        for (int m = 0; m < 12; m++) {
            if (m > 0)
                all.append("\n\n");
            all.append(OpeningHours.MONTHS[m]).append("\n").append(hoursText(m));
        }
        tvAll.setText(all);
        TextView btnAll = findViewById(R.id.btnHoursAll);
        btnAll.setOnClickListener(v -> {
            boolean show = tvAll.getVisibility() != View.VISIBLE;
            tvAll.setVisibility(show ? View.VISIBLE : View.GONE);
            btnAll.setText(show ? R.string.hours_hide_all : R.string.hours_show_all);
        });

        // טופס
        etName = findViewById(R.id.etContactName);
        etEmail = findViewById(R.id.etContactEmail);
        etMessage = findViewById(R.id.etContactMessage);
        spSubject = findViewById(R.id.spContactSubject);

        String[] subjects = new String[SUBJECTS.length];
        for (int i = 0; i < SUBJECTS.length; i++)
            subjects[i] = getString(SUBJECTS[i]);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, subjects);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spSubject.setAdapter(adapter);

        findViewById(R.id.btnContactSend).setOnClickListener(v -> submit());
    }

    /** שלוש שורות: לכל סוג יום - כניסה, סגירת קופות, סגירת הגן */
    private String hoursText(int month) {
        StringBuilder sb = new StringBuilder();
        for (int d = 0; d < OpeningHours.DAY_TYPES.length; d++) {
            String[] h = OpeningHours.get(month, d);
            if (d > 0)
                sb.append("\n");
            // ⁦...⁩ שומר על סדר השעות בתוך טקסט בעברית
            sb.append(getString(R.string.hours_row, OpeningHours.DAY_TYPES[d],
                    "⁦" + h[0] + "⁩", "⁦" + h[1] + "⁩", "⁦" + h[2] + "⁩"));
        }
        return sb.toString();
    }

    private void addRow(LinearLayout parent, String label, String value, @StringRes int action, Runnable onClick) {
        View row = LayoutInflater.from(this).inflate(R.layout.item_contact_row, parent, false);
        ((TextView) row.findViewById(R.id.tvContactLabel)).setText(label);
        ((TextView) row.findViewById(R.id.tvContactValue)).setText(value);
        if (onClick != null) {
            TextView tvAction = row.findViewById(R.id.tvContactAction);
            tvAction.setText(action);
            tvAction.setVisibility(View.VISIBLE);
            tvAction.setOnClickListener(v -> onClick.run());
            row.setOnClickListener(v -> onClick.run());
        } else {
            row.setBackground(null);
        }
        parent.addView(row);
    }

    private void submit() {
        String name = etName.getText().toString().trim();
        String replyEmail = etEmail.getText().toString().trim();
        String message = etMessage.getText().toString().trim();

        boolean ok = true;
        if (message.isEmpty()) {
            etMessage.setError(getString(R.string.error_required));
            etMessage.requestFocus();
            ok = false;
        }
        if (!replyEmail.isEmpty() && !Patterns.EMAIL_ADDRESS.matcher(replyEmail).matches()) {
            etEmail.setError(getString(R.string.contact_error_email));
            etEmail.requestFocus();
            ok = false;
        }
        if (name.isEmpty()) {
            etName.setError(getString(R.string.error_required));
            etName.requestFocus();
            ok = false;
        }
        if (!ok)
            return;

        String subject = getString(R.string.contact_mail_subject, spSubject.getSelectedItem().toString());
        String body = getString(R.string.contact_mail_body, message, name, replyEmail.isEmpty() ? "-" : replyEmail);
        String to = getString(R.string.contact_email).trim();
        if (!to.isEmpty()) {
            Uri uri = Uri.parse("mailto:" + to + "?subject=" + Uri.encode(subject) + "&body=" + Uri.encode(body));
            open(new Intent(Intent.ACTION_SENDTO, uri));
        } else {
            // אין כתובת מייל מוגדרת - שולחים דרך "שיתוף"
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_SUBJECT, subject);
            send.putExtra(Intent.EXTRA_TEXT, subject + "\n\n" + body);
            open(Intent.createChooser(send, getString(R.string.contact_send)));
        }
    }

    private void navigateToSafari() {
        Intent waze = new Intent(Intent.ACTION_VIEW, Uri.parse("https://waze.com/ul?q=" + Uri.encode("ספארי רמת גן")));
        waze.setPackage("com.waze");
        try {
            startActivity(waze);
        } catch (ActivityNotFoundException e) {
            open(new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(getString(R.string.map_navigation_query)))));
        }
    }

    private void open(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.contact_no_app, Toast.LENGTH_SHORT).show();
        }
    }
}
