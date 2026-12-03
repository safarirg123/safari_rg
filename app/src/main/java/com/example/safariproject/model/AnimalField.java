package com.example.safariproject.model;

import androidx.annotation.StringRes;

import com.example.safariproject.R;

/**
 * כל שדות הטקסט של חיה.
 * מסך העריכה, השמירה במכשיר ומסך החיה נבנים אוטומטית מהרשימה הזו -
 * כדי להוסיף שדה חדש מספיק להוסיף אותו כאן (ומחרוזת כותרת ב-strings.xml).
 */
public enum AnimalField {
    // כותרת
    NAME("name", R.string.field_name, Group.HEADER, false),
    ENGLISH_NAME("englishName", R.string.field_english, Group.HEADER, false),
    SCIENTIFIC_NAME("scientificName", R.string.field_scientific, Group.HEADER, false),
    SHORT_DESCRIPTION("shortDescription", R.string.field_short, Group.HEADER, false),

    // קצת עליי + הידעת
    DESCRIPTION("description", R.string.field_description, Group.ABOUT, true),
    FUN_FACT("funFact", R.string.field_fun_fact, Group.ABOUT, true),

    // תעודת זהות
    ANIMAL_CLASS("animalClass", R.string.field_class, Group.ID_CARD, false),
    ORDER("order", R.string.field_order, Group.ID_CARD, false),
    FAMILY("family", R.string.field_family, Group.ID_CARD, false),
    LIFESPAN("lifespan", R.string.field_lifespan, Group.ID_CARD, false),
    ADULT_WEIGHT("adultWeight", R.string.field_adult_weight, Group.ID_CARD, false),
    SEXUAL_MATURITY("sexualMaturity", R.string.field_maturity, Group.ID_CARD, false),
    GESTATION("gestation", R.string.field_gestation, Group.ID_CARD, false),
    LITTER_SIZE("litterSize", R.string.field_litter, Group.ID_CARD, false),
    BIRTH_WEIGHT("birthWeight", R.string.field_birth_weight, Group.ID_CARD, false),
    WEANING("weaning", R.string.field_weaning, Group.ID_CARD, false),
    INCUBATION("incubation", R.string.field_incubation, Group.ID_CARD, false),
    CLUTCH_SIZE("clutchSize", R.string.field_clutch, Group.ID_CARD, false),
    FLEDGING("fledging", R.string.field_fledging, Group.ID_CARD, false),
    SOCIAL_STRUCTURE("socialStructure", R.string.field_social, Group.ID_CARD, false),

    // בטבע
    HABITAT("habitat", R.string.field_habitat, Group.NATURE, false),
    DISTRIBUTION("distribution", R.string.field_distribution, Group.NATURE, true),
    ACTIVITY("activity", R.string.field_activity, Group.NATURE, false),
    DIET("diet", R.string.field_diet, Group.NATURE, false),
    CONSERVATION_STATUS("conservationStatus", R.string.field_status, Group.NATURE, false),

    // הכתבה על החיה (מוצגת כפרקים שנפתחים בלחיצה)
    PHYSICAL("physical", R.string.article_physical, Group.ARTICLE, true),
    REPRODUCTION("reproduction", R.string.article_reproduction, Group.ARTICLE, true),
    BEHAVIOR("behavior", R.string.article_behavior, Group.ARTICLE, true),
    IN_THE_WILD("inTheWild", R.string.article_wild, Group.ARTICLE, true),
    AT_SAFARI("atSafari", R.string.article_safari, Group.ARTICLE, true);

    /** קבוצות התצוגה במסך החיה */
    public enum Group {HEADER, ABOUT, ID_CARD, NATURE, ARTICLE}

    public final String key;
    @StringRes
    public final int label;
    public final Group group;
    public final boolean multiline;

    AnimalField(String key, @StringRes int label, Group group, boolean multiline) {
        this.key = key;
        this.label = label;
        this.group = group;
        this.multiline = multiline;
    }
}
