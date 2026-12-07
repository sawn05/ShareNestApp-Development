package com.example.sharecare.utils;

public final class ShakeDetector {

    public static final float SHAKE_THRESHOLD = 12f;
    public static final long COOLDOWN_MS = 2000L;

    private long lastShakeMs = Long.MIN_VALUE;

    public boolean onAccelerometer(float x, float y, float z, long nowMs) {
        if (Float.isNaN(x) || Float.isNaN(y) || Float.isNaN(z)) {
            return false;
        }

        double magnitude = Math.sqrt(x * x + y * y + z * z);
        if (magnitude < SHAKE_THRESHOLD) {
            return false;
        }

        if (lastShakeMs != Long.MIN_VALUE && nowMs - lastShakeMs < COOLDOWN_MS) {
            return false;
        }

        lastShakeMs = nowMs;
        return true;
    }

    public void reset() {
        lastShakeMs = Long.MIN_VALUE;
    }
}
