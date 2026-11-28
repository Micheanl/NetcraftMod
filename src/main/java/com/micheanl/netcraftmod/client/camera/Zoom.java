package com.micheanl.netcraftmod.client.camera;

final class Zoom {
    private static final float DEFAULT_DISTANCE = 16.0F;
    private static final float MIN_DISTANCE = 7.0F;
    private static final float MAX_DISTANCE = 26.0F;
    private static final double WHEEL_FACTOR = 1.14;
    private static final double EASE_SECONDS = 0.105;

    private float target = DEFAULT_DISTANCE;
    private float current = DEFAULT_DISTANCE;
    private long sampledAt;
    private boolean initialized;

    void scroll(int steps) {
        target = (float) Math.clamp(target * Math.pow(WHEEL_FACTOR, -(double) steps), MIN_DISTANCE, MAX_DISTANCE);
    }

    float distance(long nanos) {
        if (initialized && nanos > sampledAt) {
            double elapsed = (nanos - sampledAt) * 1.0E-9;
            current += (target - current) * (float) -Math.expm1(-elapsed / EASE_SECONDS);
            if (Math.abs(target - current) < 0.001F) {
                current = target;
            }
        }
        initialized = true;
        sampledAt = nanos;
        return current;
    }

    void reset() {
        target = DEFAULT_DISTANCE;
        current = DEFAULT_DISTANCE;
        initialized = false;
    }
}
