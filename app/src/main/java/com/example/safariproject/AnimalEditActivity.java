package com.example.safariproject;

import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.safariproject.data.SafariData;
import com.example.safariproject.model.Animal;
import com.example.safariproject.model.AnimalField;
import com.example.safariproject.model.Zone;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * מסך עריכה של חיה אחת. שדות הטקסט נבנים אוטומטית מ-AnimalField, כך שכל המידע ניתן לעריכה.
 * השינויים נשמרים במכשיר (SharedPreferences) דרך SafariData, ומופיעים בכל המסכים.
 */
public class AnimalEditActivity extends AppCompatActivity {
    public static final String EXTRA_ANIMAL_ID = "animal_id";
    /** מזהים קבועים לתיבות הטקסט, כדי ש-Android ישחזר את הטקסט אחרי סיבוב מסך */
    private static final int FIELD_ID_BASE = 0x00100000;

    private Animal animal;
    /** האזורים ברשימה הנפתחת. המקום הראשון (null) = "ללא אזור". */
    private final List<Zone> zones = new ArrayList<>();
    private final Map<AnimalField, EditText> inputs = new EnumMap<>(AnimalField.class);

    private EditText etExhibit;
    private Spinner spZone;
    private CheckBox cbBreedingProgram;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_animal_edit);
        View topBar = findViewById(R.id.topBar);
        int topBarPadding = topBar.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, 0, bars.right, bars.bottom);
            topBar.setPadding(topBar.getPaddingLeft(), bars.top + topBarPadding, topBar.getPaddingRight(), topBar.getPaddingBottom());
            return insets;
        });

        SafariData.loadSavedEdits(this);
        animal = SafariData.getAnimalById(getIntent().getIntExtra(EXTRA_ANIMAL_ID, -1));
        if (animal == null) {
            finish();
            return;
        }

        etExhibit = findViewById(R.id.etExhibit);
        spZone = findViewById(R.id.spZone);
        cbBreedingProgram = findViewById(R.id.cbBreedingProgram);
        buildFieldInputs();

        zones.add(null);
        zones.addAll(SafariData.getZones());
        List<String> zoneNames = new ArrayList<>();
        for (Zone zone : zones)
            zoneNames.add(zone == null ? getString(R.string.no_zone) : zone.getName());
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, zoneNames);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spZone.setAdapter(adapter);

        updateTitle();

        // אחרי סיבוב מסך Android משחזר בעצמו את הטקסט שהוקלד
        if (savedInstanceState == null)
            fillForm();

        findViewById(R.id.btnCancel).setOnClickListener(v -> confirmExit());
        Button btnSave = findViewById(R.id.btnSave);
        btnSave.setOnClickListener(v -> save());
        Button btnReset = findViewById(R.id.btnReset);
        btnReset.setOnClickListener(v -> confirmReset());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                confirmExit();
            }
        });
    }

    /** תיבת טקסט לכל שדה ב-AnimalField, לפי הסדר שלהם */
    private void buildFieldInputs() {
        LinearLayout container = findViewById(R.id.fieldsContainer);
        LayoutInflater inflater = LayoutInflater.from(this);
        for (AnimalField f : AnimalField.values()) {
            View row = inflater.inflate(R.layout.item_edit_field, container, false);
            TextView label = row.findViewById(R.id.tvFieldLabel);
            EditText et = row.findViewById(R.id.etField);
            label.setText(f.label);
            et.setId(FIELD_ID_BASE + f.ordinal());
            label.setLabelFor(et.getId());
            if (f.multiline) {
                et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                        | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
                et.setMinLines(3);
                et.setGravity(Gravity.TOP | Gravity.START);
            }
            if (f == AnimalField.ENGLISH_NAME || f == AnimalField.SCIENTIFIC_NAME)
                et.setTextDirection(View.TEXT_DIRECTION_LTR);
            container.addView(row);
            inputs.put(f, et);
        }
    }

    private void updateTitle() {
        ((TextView) findViewById(R.id.tvEditTitle)).setText(getString(R.string.edit_animal_title, animal.getName()));
    }

    private void fillForm() {
        for (AnimalField f : AnimalField.values())
            inputs.get(f).setText(animal.get(f));
        etExhibit.setText(String.valueOf(animal.getExhibitNumber()));
        spZone.setSelection(zoneIndex(animal.getZoneId()));
        cbBreedingProgram.setChecked(animal.isInBreedingProgram());
    }

    private void save() {
        EditText etName = inputs.get(AnimalField.NAME);
        if (text(etName).isEmpty()) {
            etName.setError(getString(R.string.error_required));
            etName.requestFocus();
            return;
        }
        Integer exhibit = parseExhibit();
        if (exhibit == null) {
            etExhibit.setError(getString(R.string.error_exhibit));
            etExhibit.requestFocus();
            return;
        }

        for (AnimalField f : AnimalField.values())
            animal.set(f, text(inputs.get(f)));
        animal.setZoneId(selectedZoneId());
        animal.setExhibitNumber(exhibit);
        animal.setBreedingProgram(cbBreedingProgram.isChecked());
        SafariData.saveAnimal(this, animal);

        Toast.makeText(this, R.string.saved_toast, Toast.LENGTH_SHORT).show();
        setResult(RESULT_OK);
        finish();
    }

    private void confirmReset() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.reset_confirm_title)
                .setMessage(getString(R.string.reset_confirm_message, animal.getName()))
                .setPositiveButton(R.string.reset_confirm_ok, (d, w) -> {
                    SafariData.resetAnimal(this, animal.getId());
                    fillForm();
                    updateTitle();
                    Toast.makeText(this, R.string.reset_toast, Toast.LENGTH_SHORT).show();
                    setResult(RESULT_OK);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    /** יציאה: אם יש שינויים שלא נשמרו - שואלים קודם. */
    private void confirmExit() {
        if (!hasUnsavedChanges()) {
            finish();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.discard_title)
                .setMessage(R.string.discard_message)
                .setPositiveButton(R.string.discard_ok, (d, w) -> finish())
                .setNegativeButton(R.string.keep_editing, null)
                .show();
    }

    private boolean hasUnsavedChanges() {
        for (AnimalField f : AnimalField.values())
            if (!text(inputs.get(f)).equals(animal.get(f)))
                return true;
        Integer exhibit = parseExhibit();
        return selectedZoneId() != animal.getZoneId()
                || exhibit == null || exhibit != animal.getExhibitNumber()
                || cbBreedingProgram.isChecked() != animal.isInBreedingProgram();
    }

    /** מחזיר את מספר החצר, 0 אם השדה ריק, או null אם הערך לא תקין. */
    private Integer parseExhibit() {
        String s = text(etExhibit);
        if (s.isEmpty())
            return 0;
        try {
            int n = Integer.parseInt(s);
            return n >= 0 ? n : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private int selectedZoneId() {
        int i = spZone.getSelectedItemPosition();
        if (i < 0 || i >= zones.size())
            return animal.getZoneId();
        Zone zone = zones.get(i);
        return zone == null ? 0 : zone.getId();
    }

    private int zoneIndex(int zoneId) {
        for (int i = 1; i < zones.size(); i++)
            if (zones.get(i).getId() == zoneId)
                return i;
        return 0;
    }

    private static String text(EditText et) {
        return et.getText().toString().trim();
    }
}
