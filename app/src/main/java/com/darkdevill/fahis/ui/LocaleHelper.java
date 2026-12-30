package com.darkdevill.fahis.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

import java.util.Locale;

/** Applies the language the user chose, independently of the phone language. */
public final class LocaleHelper {

    public static final String PREFS = "fahis";
    private static final String KEY_LANGUAGE = "language";
    private static final String KEY_THEME = "theme";

    private LocaleHelper() {
    }

    public static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** "en" or "ar". Arabic is the default for a phone set to Arabic. */
    public static String language(Context context) {
        String stored = prefs(context).getString(KEY_LANGUAGE, null);
        if (stored != null) {
            return stored;
        }
        return Locale.getDefault().getLanguage().equals("ar") ? "ar" : "en";
    }

    public static void setLanguage(Context context, String language) {
        prefs(context).edit().putString(KEY_LANGUAGE, language).apply();
    }

    /** "system", "light" or "dark". */
    public static String theme(Context context) {
        return prefs(context).getString(KEY_THEME, "system");
    }

    public static void setTheme(Context context, String theme) {
        prefs(context).edit().putString(KEY_THEME, theme).apply();
    }

    public static Context wrap(Context context) {
        Locale locale = new Locale(language(context));
        Locale.setDefault(locale);
        Configuration configuration = new Configuration(context.getResources().getConfiguration());
        configuration.setLocale(locale);
        configuration.setLayoutDirection(locale);
        return context.createConfigurationContext(configuration);
    }

    public static int themeResource(Context context) {
        switch (theme(context)) {
            case "light": return com.darkdevill.fahis.R.style.Theme_Fahis_Light;
            case "dark": return com.darkdevill.fahis.R.style.Theme_Fahis_Dark;
            default: return com.darkdevill.fahis.R.style.Theme_Fahis_System;
        }
    }

    public static String nextTheme(Context context) {
        switch (theme(context)) {
            case "system": return "light";
            case "light": return "dark";
            default: return "system";
        }
    }
}
