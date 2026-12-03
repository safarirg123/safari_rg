package com.example.safariproject;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.safariproject.data.SafariData;
import com.example.safariproject.model.Animal;
import com.example.safariproject.model.Zone;
import com.example.safariproject.util.ZoomImageView;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * מפת הספארי: מפת גן החיות ומפת השטח האפריקני, עם הגדלה והזזה. עובד בלי אינטרנט.
 * המפות הן תמונות בתוך האפליקציה (res/drawable-nodpi):
 * map_zoo_clean.png - מפת גן החיות, map_park_clean.png - מפת השטח האפריקני.
 * הכפתור "המיקום שלי" פותח את מפת ה-GPS (GPSActivity).
 * אם נכנסים מהמסך של חיה (EXTRA_ANIMAL_ID) - מוצג איפה היא נמצאת והמפה מתמקדת באזור שלה.
 */
public class SafariMapActivity extends AppCompatActivity {
    public static final String EXTRA_ANIMAL_ID = "animal_id";

    private static final String MAP_ZOO = "map_zoo_clean";
    private static final String MAP_PARK = "map_park_clean";
    /** גודל מקסימלי לתמונה בזיכרון (כדי לא לגרום ל-OutOfMemory) */
    private static final int MAX_MAP_SIZE = 2400;
    private static final float ZONE_ZOOM = 2.6f;

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    private ZoomImageView ivMap;
    private View loadingView, errorView;
    private TextView tabZoo, tabPark;
    private boolean showingPark = false;
    private Bitmap zooBitmap, parkBitmap;
    private Zone focusZone;
    private boolean destroyed = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_safari_map);
        View topBar = findViewById(R.id.topBar);
        int topPadding = topBar.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, 0, bars.right, bars.bottom);
            topBar.setPadding(topBar.getPaddingLeft(), topPadding + bars.top, topBar.getPaddingRight(), topBar.getPaddingBottom());
            return insets;
        });

        ivMap = findViewById(R.id.ivMap);
        loadingView = findViewById(R.id.loadingView);
        errorView = findViewById(R.id.errorView);
        tabZoo = findViewById(R.id.tabZoo);
        tabPark = findViewById(R.id.tabPark);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        tabZoo.setOnClickListener(v -> showMap(false));
        tabPark.setOnClickListener(v -> showMap(true));
        findViewById(R.id.btnNavigate).setOnClickListener(v -> navigateToSafari());
        // מפת ה-GPS (Google Maps עם המיקום שלי) - GPSActivity
        findViewById(R.id.btnMyLocation).setOnClickListener(v -> startActivity(new Intent(this, GPSActivity.class)));
        findViewById(R.id.btnShowWholeMap).setOnClickListener(v -> ivMap.resetZoom());
        // אם אין מפה של השטח האפריקני - מסתירים את הלשונית שלה
        if (mapRes(MAP_PARK) == 0)
            tabPark.setVisibility(View.GONE);

        // חיה שנבחרה
        SafariData.loadSavedEdits(this);
        Animal animal = SafariData.getAnimalById(getIntent().getIntExtra(EXTRA_ANIMAL_ID, -1));
        if (animal != null)
            showAnimalBanner(animal);

        boolean startOnPark = focusZone != null && focusZone.isOnParkMap() && mapRes(MAP_PARK) != 0;
        if (savedInstanceState != null)
            startOnPark = savedInstanceState.getBoolean("park", startOnPark);
        showMap(startOnPark);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putBoolean("park", showingPark);
    }

    @Override
    protected void onDestroy() {
        destroyed = true;
        super.onDestroy();
    }

    /** מזהה התמונה של המפה, או 0 אם היא לא קיימת בפרויקט */
    private int mapRes(String name) {
        return getResources().getIdentifier(name, "drawable", getPackageName());
    }

    private void showAnimalBanner(Animal animal) {
        focusZone = SafariData.getZoneById(animal.getZoneId());
        View banner = findViewById(R.id.animalBanner);
        int color = focusZone != null ? focusZone.getColor() : ContextCompat.getColor(this, R.color.safari_brown);
        banner.setBackgroundColor(color);
        banner.setVisibility(View.VISIBLE);

        String location;
        if (focusZone != null && animal.getExhibitNumber() > 0)
            location = getString(R.string.map_location_exhibit, animal.getExhibitNumber(), focusZone.getName());
        else if (focusZone != null)
            location = focusZone.getName();
        else
            location = getString(R.string.location_unknown);
        ((TextView) findViewById(R.id.tvBannerName)).setText(animal.getName());
        ((TextView) findViewById(R.id.tvBannerLocation)).setText(location);
    }

    private void showMap(boolean park) {
        showingPark = park;
        styleTab(tabZoo, !park);
        styleTab(tabPark, park);

        Bitmap cached = park ? parkBitmap : zooBitmap;
        if (cached != null) {
            display(cached);
            return;
        }
        ivMap.setImageDrawable(null);
        loadingView.setVisibility(View.VISIBLE);
        errorView.setVisibility(View.GONE);

        int resId = mapRes(park ? MAP_PARK : MAP_ZOO);
        Resources res = getResources();
        EXECUTOR.execute(() -> {
            final Bitmap result = resId == 0 ? null : decode(res, resId);
            main.post(() -> {
                if (destroyed)
                    return;
                if (park)
                    parkBitmap = result;
                else
                    zooBitmap = result;
                if (showingPark != park)
                    return; // המשתמש עבר למפה השנייה בינתיים
                loadingView.setVisibility(View.GONE);
                if (result == null)
                    errorView.setVisibility(View.VISIBLE);
                else
                    display(result);
            });
        });
    }

    private void display(Bitmap bitmap) {
        loadingView.setVisibility(View.GONE);
        errorView.setVisibility(View.GONE);
        ivMap.setImageBitmap(bitmap);
        // מתמקדים באזור של החיה רק במפה שבה האזור נמצא
        if (focusZone != null && focusZone.isOnParkMap() == showingPark)
            ivMap.focusOn(focusZone.getMapFocusX(), focusZone.getMapFocusY(),
                    focusZone.isOnParkMap() ? 1f : ZONE_ZOOM);
        else
            ivMap.resetZoom();
    }

    private void styleTab(TextView tab, boolean selected) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(20 * getResources().getDisplayMetrics().density);
        if (selected) {
            bg.setColor(ContextCompat.getColor(this, R.color.white));
            tab.setTextColor(ContextCompat.getColor(this, R.color.safari_green));
        } else {
            bg.setColor(0x33FFFFFF);
            tab.setTextColor(ContextCompat.getColor(this, R.color.white));
        }
        tab.setBackground(bg);
    }

    private void navigateToSafari() {
        // קודם Waze, ואם אין - כל אפליקציית מפות
        Intent waze = new Intent(Intent.ACTION_VIEW, Uri.parse("https://waze.com/ul?q=" + Uri.encode("ספארי רמת גן")));
        waze.setPackage("com.waze");
        try {
            startActivity(waze);
        } catch (ActivityNotFoundException e) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("geo:0,0?q=" + Uri.encode(getString(R.string.map_navigation_query)))));
            } catch (ActivityNotFoundException e2) {
                Toast.makeText(this, R.string.contact_no_app, Toast.LENGTH_SHORT).show();
            }
        }
    }

    /** טוען את המפה מוקטנת כך שלא תעבור MAX_MAP_SIZE. */
    private static Bitmap decode(Resources res, int resId) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        o.inScaled = false;
        BitmapFactory.decodeResource(res, resId, o);
        if (o.outWidth <= 0 || o.outHeight <= 0)
            return null;
        int sample = 1;
        while (Math.max(o.outWidth, o.outHeight) / sample > MAX_MAP_SIZE)
            sample *= 2;
        o.inJustDecodeBounds = false;
        o.inSampleSize = sample;
        return BitmapFactory.decodeResource(res, resId, o);
    }
}
