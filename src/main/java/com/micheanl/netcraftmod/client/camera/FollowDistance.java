package com.micheanl.netcraftmod.client.camera;

final class FollowDistance {
    private static final double RECOVERY_SECONDS = 0.18;
    private float current;
    private long lastNanos;
    private boolean recovering;

    float update(float requested, float clearDistance, long nanos) {
        if (!recovering || clearDistance <= current) {
            current = clearDistance;
        } else if (nanos > lastNanos) {
            double elapsed = (nanos - lastNanos) * 1.0E-9;
            float progress = (float) -Math.expm1(-elapsed / RECOVERY_SECONDS);
            current = Math.min(clearDistance, current + (clearDistance - current) * progress);
        }
        recovering = requested - current > 0.001F;
        lastNanos = nanos;
        return current;
    }

    void reset() {
        recovering = false;
    }
}
