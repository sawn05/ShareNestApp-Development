package com.example.sharecare.utils;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ShakeDetectorTest {

    @Test
    public void onAccelerometer_detectsStrongShake() {
        ShakeDetector detector = new ShakeDetector();

        assertTrue(detector.onAccelerometer(0f, 0f, 20f, 1000L));
    }

    @Test
    public void onAccelerometer_ignoresNormalMovement() {
        ShakeDetector detector = new ShakeDetector();

        assertFalse(detector.onAccelerometer(0f, 0f, 10f, 1000L));
    }

    @Test
    public void onAccelerometer_blocksShakeDuringCooldown() {
        ShakeDetector detector = new ShakeDetector();

        assertTrue(detector.onAccelerometer(0f, 0f, 20f, 1000L));
        assertFalse(detector.onAccelerometer(0f, 0f, 20f, 2500L));
        assertTrue(detector.onAccelerometer(0f, 0f, 20f, 3000L));
    }

    @Test
    public void reset_allowsShakeAgainImmediately() {
        ShakeDetector detector = new ShakeDetector();

        assertTrue(detector.onAccelerometer(0f, 0f, 20f, 1000L));
        detector.reset();
        assertTrue(detector.onAccelerometer(0f, 0f, 20f, 1500L));
    }

    @Test
    public void onAccelerometer_ignoresInvalidSample() {
        ShakeDetector detector = new ShakeDetector();

        assertFalse(detector.onAccelerometer(Float.NaN, 0f, 20f, 1000L));
    }
}
