package com.example.safariproject;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.ColorInt;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.safariproject.data.SafariData;
import com.example.safariproject.model.Animal;
import com.example.safariproject.model.Zone;
import com.example.safariproject.util.ImageLoader;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * דף הנחיתה של האפליקציה: אזורי הספארי ורשימת החיות (לפי אתר הספארי).
 * לחיצה על אזור מסננת את רשימת החיות, לחיצה על חיה פותחת את המסך שלה.
 */
public class LandingActivity extends AppCompatActivity {
    /** אזור שנבחר לסינון. 0 = הכול */
    private static final int ALL_ZONES = 0;
    private static final int[] HERO_IMAGES = {
            R.drawable.splash_giraffe, R.drawable.splash_elephant, R.drawable.splash_rhino,
            R.drawable.splash_tiger, R.drawable.splash_flamingo, R.drawable.splash_meerkat
    };

    private LinearLayout zonesContainer;
    private LinearLayout animalsContainer;
    private TextView tvZoneDescription;
    private TextView tvAnimalsCount;
    private final List<View> zoneViews = new ArrayList<>();
    private int selectedZoneId = ALL_ZONES;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_landing);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom);
            return insets;
        });

        zonesContainer = findViewById(R.id.zonesContainer);
        animalsContainer = findViewById(R.id.animalsContainer);
        tvZoneDescription = findViewById(R.id.tvZoneDescription);
        tvAnimalsCount = findViewById(R.id.tvAnimalsCount);

        ImageView ivHero = findViewById(R.id.ivHero);
        int heroRes = HERO_IMAGES[new Random().nextInt(HERO_IMAGES.length)];
        ImageLoader.load(ivHero, heroRes, getResources().getDisplayMetrics().widthPixels, dp(280));

        Button btnOpenMap = findViewById(R.id.btnOpenMap);
        btnOpenMap.setOnClickListener(v -> startActivity(new Intent(this, SafariMapActivity.class)));

        Button btnContact = findViewById(R.id.btnContact);
        btnContact.setOnClickListener(v -> startActivity(new Intent(this, ContactActivity.class)));

        SafariData.loadSavedEdits(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // בונים מחדש בכל חזרה למסך, כדי שעריכות של חיות (שם, אזור...) יופיעו מיד
        buildZones();
        selectZone(selectedZoneId);
    }

    private void buildZones() {
        LayoutInflater inflater = LayoutInflater.from(this);
        zonesContainer.removeAllViews();
        zoneViews.clear();

        // כרטיס "הכול"
        addZoneCard(inflater, ALL_ZONES, getString(R.string.all_zones),
                SafariData.getAnimals().size(), ContextCompat.getColor(this, R.color.safari_green));

        for (Zone zone : SafariData.getZones())
            addZoneCard(inflater, zone.getId(), zone.getName(),
                    SafariData.getAnimalsByZone(zone.getId()).size(), zone.getColor());
    }

    private void addZoneCard(LayoutInflater inflater, int zoneId, String name, int count, @ColorInt int color) {
        View card = inflater.inflate(R.layout.item_zone, zonesContainer, false);
        ((TextView) card.findViewById(R.id.tvZoneName)).setText(name);
        ((TextView) card.findViewById(R.id.tvZoneCount)).setText(getString(R.string.animals_count, count));
        card.setTag(zoneId);
        card.setTag(R.id.tvZoneName, color);
        card.setBackground(roundedBackground(color, 16, false));
        card.setOnClickListener(v -> selectZone(zoneId));
        zonesContainer.addView(card);
        zoneViews.add(card);
    }

    private void selectZone(int zoneId) {
        selectedZoneId = zoneId;

        // הדגשת הכרטיס שנבחר
        for (View card : zoneViews) {
            boolean selected = ((int) card.getTag()) == zoneId;
            int color = (int) card.getTag(R.id.tvZoneName);
            card.setBackground(roundedBackground(color, 16, selected));
            card.setAlpha(selected || zoneId == ALL_ZONES ? 1f : 0.65f);
        }

        Zone zone = SafariData.getZoneById(zoneId);
        if (zone != null) {
            tvZoneDescription.setText(zone.getDescription());
            tvZoneDescription.setVisibility(View.VISIBLE);
        } else {
            tvZoneDescription.setVisibility(View.GONE);
        }

        List<Animal> animals = zoneId == ALL_ZONES
                ? SafariData.getAnimals()
                : SafariData.getAnimalsByZone(zoneId);
        showAnimals(animals);
    }

    private void showAnimals(List<Animal> animals) {
        animalsContainer.removeAllViews();
        tvAnimalsCount.setText(getString(R.string.animals_count, animals.size()));
        LayoutInflater inflater = LayoutInflater.from(this);
        int imageSize = dp(96);

        for (Animal animal : animals) {
            View row = inflater.inflate(R.layout.item_animal, animalsContainer, false);

            ImageView iv = row.findViewById(R.id.ivAnimal);
            iv.setClipToOutline(true);
            iv.setContentDescription(getString(R.string.animal_image_description, animal.getName()));
            Zone zone = SafariData.getZoneById(animal.getZoneId());
            int placeholderColor = zone != null ? zone.getColor() : ContextCompat.getColor(this, R.color.safari_green);
            ImageLoader.loadOrPlaceholder(iv, animal.getImageRes(), imageSize, imageSize, placeholderColor, dp(12));

            ((TextView) row.findViewById(R.id.tvAnimalName)).setText(animal.getName());
            ((TextView) row.findViewById(R.id.tvAnimalShort)).setText(animal.getShortDescription());

            TextView tvZone = row.findViewById(R.id.tvAnimalZone);
            if (zone != null) {
                tvZone.setText(zone.getName());
                tvZone.setBackground(roundedBackground(zone.getColor(), 10, false));
            } else {
                tvZone.setVisibility(View.GONE);
            }

            TextView tvExhibit = row.findViewById(R.id.tvAnimalExhibit);
            if (animal.getExhibitNumber() > 0)
                tvExhibit.setText(getString(R.string.exhibit_number, animal.getExhibitNumber()));
            else
                tvExhibit.setVisibility(View.GONE);

            row.setOnClickListener(v -> {
                Intent it = new Intent(this, AnimalDetailActivity.class);
                it.putExtra(AnimalDetailActivity.EXTRA_ANIMAL_ID, animal.getId());
                startActivity(it);
            });
            animalsContainer.addView(row);
        }
    }

    private GradientDrawable roundedBackground(@ColorInt int color, int radiusDp, boolean outlined) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        if (outlined)
            d.setStroke(dp(3), Color.parseColor("#6B2B1A"));
        return d;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
