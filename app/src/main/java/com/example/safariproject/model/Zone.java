package com.example.safariproject.model;

import androidx.annotation.ColorInt;

/**
 * אזור בספארי (מתאים לאזור צבעוני במפות של הספארי).
 * onParkMap - האם האזור מופיע במפת השטח האפריקני (אחרת - במפת גן החיות).
 * mapFocusX/Y - מרכז האזור במפה, כשבר בין 0 ל-1 מרוחב/גובה התמונה (לזום אוטומטי).
 */
public class Zone {
    private final int id;
    private final String name;
    private final String description;
    @ColorInt
    private final int color;
    private final boolean onParkMap;
    private final float mapFocusX;
    private final float mapFocusY;

    public Zone(int id, String name, String description, @ColorInt int color,
                boolean onParkMap, float mapFocusX, float mapFocusY) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.color = color;
        this.onParkMap = onParkMap;
        this.mapFocusX = mapFocusX;
        this.mapFocusY = mapFocusY;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    @ColorInt
    public int getColor() {
        return color;
    }

    public boolean isOnParkMap() {
        return onParkMap;
    }

    public float getMapFocusX() {
        return mapFocusX;
    }

    public float getMapFocusY() {
        return mapFocusY;
    }
}
