package com.example.sharecare.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import com.example.sharecare.utils.AppearanceModeResolver.Band;
import com.example.sharecare.utils.AppearanceModeResolver.Mode;
import com.example.sharecare.utils.AppearanceModeResolver.Theme;

import org.junit.Test;

public class AppearanceModeResolverTest {

    @Test
    public void modeFromValue_readsStoredModes() {
        assertSame(Mode.AUTO, AppearanceModeResolver.modeFromValue("auto"));
        assertSame(Mode.LIGHT, AppearanceModeResolver.modeFromValue("light"));
        assertSame(Mode.DARK, AppearanceModeResolver.modeFromValue("dark"));
    }

    @Test
    public void modeFromValue_fallsBackToAutoForUnknownValues() {
        assertSame(Mode.AUTO, AppearanceModeResolver.modeFromValue(null));
        assertSame(Mode.AUTO, AppearanceModeResolver.modeFromValue("system"));
    }

    @Test
    public void valueFor_usesStableStoredValues() {
        assertEquals("auto", AppearanceModeResolver.valueFor(Mode.AUTO));
        assertEquals("light", AppearanceModeResolver.valueFor(Mode.LIGHT));
        assertEquals("dark", AppearanceModeResolver.valueFor(Mode.DARK));
    }

    @Test
    public void bandFor_classifiesExampleLuxLevels() {
        assertSame(Band.LOW, AppearanceModeResolver.bandFor(35f));
        assertSame(Band.MID, AppearanceModeResolver.bandFor(180f));
        assertSame(Band.HIGH, AppearanceModeResolver.bandFor(420f));
    }

    @Test
    public void bandFor_usesInclusiveBoundaryValues() {
        assertSame(Band.LOW, AppearanceModeResolver.bandFor(80f));
        assertSame(Band.MID, AppearanceModeResolver.bandFor(81f));
        assertSame(Band.MID, AppearanceModeResolver.bandFor(299f));
        assertSame(Band.HIGH, AppearanceModeResolver.bandFor(300f));
    }

    @Test
    public void themeFor_fixedModesIgnoreSensorReading() {
        assertSame(Theme.LIGHT, AppearanceModeResolver.themeFor(Mode.LIGHT, Band.LOW, Theme.DARK));
        assertSame(Theme.DARK, AppearanceModeResolver.themeFor(Mode.DARK, Band.HIGH, Theme.LIGHT));
    }

    @Test
    public void themeFor_autoUsesDarkInLowLightAndLightInHighLight() {
        assertSame(Theme.DARK, AppearanceModeResolver.themeFor(Mode.AUTO, Band.LOW, Theme.LIGHT));
        assertSame(Theme.LIGHT, AppearanceModeResolver.themeFor(Mode.AUTO, Band.HIGH, Theme.DARK));
    }

    @Test
    public void themeFor_autoKeepsCurrentThemeInMiddleBand() {
        assertSame(Theme.LIGHT, AppearanceModeResolver.themeFor(Mode.AUTO, Band.MID, Theme.LIGHT));
        assertSame(Theme.DARK, AppearanceModeResolver.themeFor(Mode.AUTO, Band.MID, Theme.DARK));
    }

    @Test
    public void themeFor_autoStartsLightWhenCurrentThemeIsUnknown() {
        assertSame(Theme.LIGHT, AppearanceModeResolver.themeFor(Mode.AUTO, Band.MID, null));
    }

    @Test
    public void themeForModeSwitch_autoWithLowLuxAppliesDarkImmediately() {
        assertSame(Theme.DARK,
                AppearanceModeResolver.themeForModeSwitch(Mode.AUTO, 0f, Theme.LIGHT));
    }

    @Test
    public void themeForModeSwitch_fixedModeIgnoresLastLux() {
        assertSame(Theme.LIGHT,
                AppearanceModeResolver.themeForModeSwitch(Mode.LIGHT, 0f, Theme.DARK));
        assertSame(Theme.DARK,
                AppearanceModeResolver.themeForModeSwitch(Mode.DARK, 500f, Theme.LIGHT));
    }

    @Test
    public void themeForModeSwitch_unknownLuxKeepsCurrentTheme() {
        assertSame(Theme.DARK,
                AppearanceModeResolver.themeForModeSwitch(Mode.AUTO, -1f, Theme.DARK));
        assertSame(Theme.LIGHT,
                AppearanceModeResolver.themeForModeSwitch(Mode.AUTO, Float.NaN, null));
    }
}
