package com.example.sharecare.utils;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

import com.example.sharecare.utils.AppearanceModeResolver.Mode;
import com.example.sharecare.utils.AppearanceModeResolver.Theme;

public final class AppearancePreferences {

    private static final String PREFS_NAME = "sharecare_appearance";
    private static final String KEY_MODE = "mode";
    private static final String KEY_THEME = "theme";

    private AppearancePreferences() {
    }

    public static Mode getMode(Context context) {
        return AppearanceModeResolver.modeFromValue(preferences(context).getString(KEY_MODE, "auto"));
    }

    public static void setMode(Context context, Mode mode) {
        preferences(context).edit()
                .putString(KEY_MODE, AppearanceModeResolver.valueFor(mode))
                .apply();
    }

    public static Theme getCurrentTheme(Context context) {
        return themeFromValue(preferences(context).getString(KEY_THEME, "light"));
    }

    public static void setCurrentTheme(Context context, Theme theme) {
        preferences(context).edit()
                .putString(KEY_THEME, themeValue(theme))
                .apply();
    }

    public static void applyStoredTheme(Context context) {
        Mode mode = getMode(context);
        Theme theme = mode == Mode.AUTO
                ? getCurrentTheme(context)
                : mode == Mode.DARK ? Theme.DARK : Theme.LIGHT;
        applyNightMode(theme);
    }

    public static void applyNightMode(Theme theme) {
        AppCompatDelegate.setDefaultNightMode(
                theme == Theme.DARK
                        ? AppCompatDelegate.MODE_NIGHT_YES
                        : AppCompatDelegate.MODE_NIGHT_NO
        );
    }

    private static Theme themeFromValue(String value) {
        return "dark".equalsIgnoreCase(value) ? Theme.DARK : Theme.LIGHT;
    }

    private static String themeValue(Theme theme) {
        return theme == Theme.DARK ? "dark" : "light";
    }

    private static SharedPreferences preferences(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
