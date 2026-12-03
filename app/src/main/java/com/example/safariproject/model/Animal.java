package com.example.safariproject.model;

import androidx.annotation.DrawableRes;

import java.util.EnumMap;
import java.util.Map;

/**
 * חיה בספארי.
 * id = מזהה קבוע של החיה (משמש גם לשמירת העריכות במכשיר).
 * zoneId = 0 אם המיקום בספארי לא ידוע. exhibitNumber = 0 אם אין מספר חצר.
 * imageRes = 0 אם אין תמונה - מוצג סמל במקום.
 * שדות הטקסט נשמרים לפי AnimalField; המזהה והתמונה קבועים, כל השאר ניתן לעריכה.
 */
public class Animal {
    private final int id;
    @DrawableRes
    private final int imageRes;
    private int zoneId;
    private int exhibitNumber;
    /** האם המין משתתף בתוכנית הרבייה האירופית למינים בסכנה (EEP) */
    private boolean breedingProgram;
    private final Map<AnimalField, String> fields = new EnumMap<>(AnimalField.class);

    public Animal(int id, @DrawableRes int imageRes, int zoneId, int exhibitNumber) {
        this.id = id;
        this.imageRes = imageRes;
        this.zoneId = zoneId;
        this.exhibitNumber = exhibitNumber;
    }

    /** קובע ערך לשדה ומחזיר את החיה (כדי לכתוב בשרשרת). */
    public Animal with(AnimalField field, String value) {
        set(field, value);
        return this;
    }

    public Animal withBreedingProgram(boolean value) {
        breedingProgram = value;
        return this;
    }

    /** הערך של שדה, או "" אם אין */
    public String get(AnimalField field) {
        String v = fields.get(field);
        return v == null ? "" : v;
    }

    public void set(AnimalField field, String value) {
        if (value == null || value.trim().isEmpty())
            fields.remove(field);
        else
            fields.put(field, value.trim());
    }

    public int getId() {
        return id;
    }

    @DrawableRes
    public int getImageRes() {
        return imageRes;
    }

    public int getZoneId() {
        return zoneId;
    }

    public void setZoneId(int zoneId) {
        this.zoneId = zoneId;
    }

    public int getExhibitNumber() {
        return exhibitNumber;
    }

    public void setExhibitNumber(int exhibitNumber) {
        this.exhibitNumber = exhibitNumber;
    }

    public boolean isInBreedingProgram() {
        return breedingProgram;
    }

    public void setBreedingProgram(boolean breedingProgram) {
        this.breedingProgram = breedingProgram;
    }

    // קיצורים לשדות הנפוצים
    public String getName() {
        return get(AnimalField.NAME);
    }

    public String getShortDescription() {
        return get(AnimalField.SHORT_DESCRIPTION);
    }

    public String getDescription() {
        return get(AnimalField.DESCRIPTION);
    }

    public String getFunFact() {
        return get(AnimalField.FUN_FACT);
    }

    /** מעתיק את כל השדות הניתנים לעריכה מחיה אחרת (משמש לשחזור המידע המקורי). */
    public void copyEditableFieldsFrom(Animal other) {
        zoneId = other.zoneId;
        exhibitNumber = other.exhibitNumber;
        breedingProgram = other.breedingProgram;
        fields.clear();
        fields.putAll(other.fields);
    }
}
