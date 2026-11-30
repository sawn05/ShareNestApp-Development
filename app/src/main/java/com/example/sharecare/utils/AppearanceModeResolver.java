package com.example.sharecare.utils;

public final class AppearanceModeResolver {

    public enum Mode {
        AUTO,
        LIGHT,
        DARK
    }

    public enum Band {
        LOW,
        MID,
        HIGH
    }

    public enum Theme {
        LIGHT,
        DARK
    }

    public static final float LOW_LUX_LIMIT = 80f;
    public static final float HIGH_LUX_LIMIT = 300f;

    private AppearanceModeResolver() {
    }

    public static Mode modeFromValue(String value) {
        if ("light".equalsIgnoreCase(value)) {
            return Mode.LIGHT;
        }
        if ("dark".equalsIgnoreCase(value)) {
            return Mode.DARK;
        }
        return Mode.AUTO;
    }

    public static String valueFor(Mode mode) {
        if (mode == Mode.DARK) {
            return "dark";
        }
        if (mode == Mode.LIGHT) {
            return "light";
        }
        return "auto";
    }

    public static Band bandFor(float lux) {
        if (Float.isNaN(lux) || lux > LOW_LUX_LIMIT && lux < HIGH_LUX_LIMIT) {
            return Band.MID;
        }
        return lux <= LOW_LUX_LIMIT ? Band.LOW : Band.HIGH;
    }

    public static Theme themeFor(Mode mode, Band band, Theme currentTheme) {
        Mode resolvedMode = mode == null ? Mode.AUTO : mode;
        if (resolvedMode == Mode.LIGHT) {
            return Theme.LIGHT;
        }
        if (resolvedMode == Mode.DARK) {
            return Theme.DARK;
        }
        if (band == Band.LOW) {
            return Theme.DARK;
        }
        if (band == Band.HIGH) {
            return Theme.LIGHT;
        }
        return currentTheme == null ? Theme.LIGHT : currentTheme;
    }

    public static Theme themeForModeSwitch(Mode mode, float lastLux, Theme currentTheme) {
        if (lastLux < 0f || Float.isNaN(lastLux)) {
            return currentTheme == null ? Theme.LIGHT : currentTheme;
        }
        return themeFor(mode, bandFor(lastLux), currentTheme);
    }
}
