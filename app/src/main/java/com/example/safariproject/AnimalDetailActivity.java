package com.example.safariproject;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.safariproject.data.SafariData;
import com.example.safariproject.model.Animal;
import com.example.safariproject.model.AnimalField;
import com.example.safariproject.model.Zone;
import com.example.safariproject.util.ImageLoader;

/**
 * מסך פרטים של חיה אחת: כל המידע מחולק לכרטיסים -
 * איפה אני בספארי, תעודת זהות, בטבע, ו"הכירו אותי" (פרקים שנפתחים בלחיצה).
 */
public class AnimalDetailActivity extends AppCompatActivity {
    public static final String EXTRA_ANIMAL_ID = "animal_id";

    private int animalId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_animal_detail);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom);
            findViewById(R.id.btnBack).setTranslationY(systemBars.top);
            findViewById(R.id.btnEdit).setTranslationY(systemBars.top);
            return insets;
        });

        animalId = getIntent().getIntExtra(EXTRA_ANIMAL_ID, -1);
        SafariData.loadSavedEdits(this);
        if (SafariData.getAnimalById(animalId) == null) {
            finish();
            return;
        }

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnEdit).setOnClickListener(v -> {
            Intent it = new Intent(this, AnimalEditActivity.class);
            it.putExtra(AnimalEditActivity.EXTRA_ANIMAL_ID, animalId);
            startActivity(it);
        });

        Button btnShowOnMap = findViewById(R.id.btnShowOnMap);
        btnShowOnMap.setOnClickListener(v -> {
            Intent it = new Intent(this, SafariMapActivity.class);
            it.putExtra(SafariMapActivity.EXTRA_ANIMAL_ID, animalId);
            startActivity(it);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // מציגים מחדש בכל חזרה למסך, כדי שעריכות יופיעו מיד
        Animal animal = SafariData.getAnimalById(animalId);
        if (animal != null)
            bind(animal);
    }

    private void bind(Animal animal) {
        Zone zone = SafariData.getZoneById(animal.getZoneId());
        float density = getResources().getDisplayMetrics().density;
        int zoneColor = zone != null ? zone.getColor() : getResources().getColor(R.color.safari_green, getTheme());

        ImageView iv = findViewById(R.id.ivDetailImage);
        iv.setContentDescription(getString(R.string.animal_image_description, animal.getName()));
        ImageLoader.loadOrPlaceholder(iv, animal.getImageRes(),
                getResources().getDisplayMetrics().widthPixels, Math.round(360 * density), zoneColor, 0);
        if (animal.getImageRes() == 0) {
            // סמל גדול במרכז במקום תמונה
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            int pad = Math.round(110 * density);
            iv.setPadding(pad, pad, pad, pad);
        } else {
            iv.setPadding(0, 0, 0, 0);
        }

        ((TextView) findViewById(R.id.tvDetailName)).setText(animal.getName());
        setTextOrHide(findViewById(R.id.tvDetailEnglish), animal.get(AnimalField.ENGLISH_NAME));
        setTextOrHide(findViewById(R.id.tvDetailScientific), animal.get(AnimalField.SCIENTIFIC_NAME));
        ((TextView) findViewById(R.id.tvDetailDescription)).setText(animal.getDescription());
        ((TextView) findViewById(R.id.tvDetailFunFact)).setText(animal.getFunFact());
        findViewById(R.id.funFactBox).setVisibility(isEmpty(animal.getFunFact()) ? View.GONE : View.VISIBLE);

        TextView tvZone = findViewById(R.id.tvDetailZone);
        if (zone != null) {
            tvZone.setText(zone.getName());
            tvZone.setBackground(rounded(zoneColor, 12 * density));
            tvZone.setVisibility(View.VISIBLE);
        } else {
            tvZone.setVisibility(View.GONE);
        }
        findViewById(R.id.funFactBox).setBackground(rounded(zoneColor, 16 * density));

        LinearLayout cards = findViewById(R.id.factsContainer);
        cards.removeAllViews();

        // כרטיס 1: איפה אני בספארי
        String location = "";
        if (zone != null)
            location = zone.getName();
        if (animal.getExhibitNumber() > 0) {
            String exhibit = getString(R.string.exhibit_number, animal.getExhibitNumber());
            location = location.isEmpty() ? exhibit : location + " · " + exhibit;
        }
        if (location.isEmpty())
            location = getString(R.string.location_unknown);
        LinearLayout where = addCard(cards, R.string.card_location);
        addValue(where, location);
        if (animal.isInBreedingProgram())
            addNote(where, getString(R.string.breeding_program_note));

        // כרטיס 2: תעודת זהות, כרטיס 3: בטבע
        addFieldCard(cards, R.string.card_id, animal, AnimalField.Group.ID_CARD);
        addFieldCard(cards, R.string.card_nature, animal, AnimalField.Group.NATURE);

        // כרטיס 4: הכירו אותי - פרקים שנפתחים ונסגרים בלחיצה
        LinearLayout article = null;
        for (AnimalField f : AnimalField.values()) {
            if (f.group != AnimalField.Group.ARTICLE || isEmpty(animal.get(f)))
                continue;
            if (article == null)
                article = addCard(cards, R.string.card_article);
            addExpandable(article, getString(f.label), animal.get(f));
        }
    }

    /** פרק שנפתח ונסגר בלחיצה על הכותרת */
    private void addExpandable(LinearLayout parent, String title, String body) {
        View section = LayoutInflater.from(this).inflate(R.layout.item_article_section, parent, false);
        TextView tvTitle = section.findViewById(R.id.tvSectionTitle);
        TextView tvBody = section.findViewById(R.id.tvSectionBody);
        tvBody.setText(body);
        Runnable update = () -> tvTitle.setText((tvBody.getVisibility() == View.VISIBLE ? "▾  " : "◂  ") + title);
        update.run();
        tvTitle.setOnClickListener(v -> {
            tvBody.setVisibility(tvBody.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
            update.run();
        });
        parent.addView(section);
    }

    /** כרטיס עם כל השדות של קבוצה מסוימת. שדות ריקים לא מוצגים; כרטיס ריק לא מוצג. */
    private void addFieldCard(LinearLayout parent, @StringRes int title, Animal animal, AnimalField.Group group) {
        LinearLayout rows = null;
        for (AnimalField f : AnimalField.values()) {
            if (f.group != group || isEmpty(animal.get(f)))
                continue;
            if (rows == null)
                rows = addCard(parent, title);
            TextView tvLabel = (TextView) LayoutInflater.from(this).inflate(R.layout.item_fact_label, rows, false);
            tvLabel.setText(f.label);
            rows.addView(tvLabel);
            addValue(rows, animal.get(f));
        }
    }

    private LinearLayout addCard(LinearLayout parent, @StringRes int title) {
        View card = LayoutInflater.from(this).inflate(R.layout.item_fact_card, parent, false);
        ((TextView) card.findViewById(R.id.tvCardTitle)).setText(title);
        parent.addView(card);
        return card.findViewById(R.id.cardRows);
    }

    private void addValue(LinearLayout rows, String value) {
        TextView tv = (TextView) LayoutInflater.from(this).inflate(R.layout.item_fact_value, rows, false);
        tv.setText(value);
        rows.addView(tv);
    }

    private void addNote(LinearLayout rows, String text) {
        TextView tv = (TextView) LayoutInflater.from(this).inflate(R.layout.item_fact_label, rows, false);
        tv.setText(text);
        tv.setTextColor(getResources().getColor(R.color.safari_green, getTheme()));
        rows.addView(tv);
    }

    private static void setTextOrHide(TextView tv, String text) {
        tv.setText(text);
        tv.setVisibility(isEmpty(text) ? View.GONE : View.VISIBLE);
    }

    private static boolean isEmpty(String s) {
        return s == null || s.trim().isEmpty();
    }

    private GradientDrawable rounded(int color, float radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radiusPx);
        return d;
    }
}
