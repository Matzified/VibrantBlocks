package net.vibrantblocks.core;

/**
 * Per-block saturation and lightness adjustment rule.
 */
public record BlockAdjustment(boolean enabled, float saturation, float lightness, long updatedAt) {
    public static final float MIN_SATURATION = -1.0f;
    public static final float MAX_SATURATION = 1.0f;
    public static final float MIN_LIGHTNESS = -0.5f;
    public static final float MAX_LIGHTNESS = 0.5f;
    private static final float EPSILON = 1.0e-4f;

    public BlockAdjustment {
        saturation = sanitize(saturation, MIN_SATURATION, MAX_SATURATION);
        lightness = sanitize(lightness, MIN_LIGHTNESS, MAX_LIGHTNESS);
        if (updatedAt < 0L) {
            updatedAt = 0L;
        }
    }

    public static BlockAdjustment neutral(long updatedAt) {
        return new BlockAdjustment(true, 0.0f, 0.0f, updatedAt);
    }

    public boolean isEffective() {
        return enabled && (Math.abs(saturation) > EPSILON || Math.abs(lightness) > EPSILON);
    }

    public BlockAdjustment withValues(float newSaturation, float newLightness, long timestamp) {
        return new BlockAdjustment(enabled, newSaturation, newLightness, timestamp);
    }

    public BlockAdjustment withEnabled(boolean newEnabled, long timestamp) {
        return new BlockAdjustment(newEnabled, saturation, lightness, timestamp);
    }

    public BlockAdjustment zeroed(long timestamp) {
        return new BlockAdjustment(enabled, 0.0f, 0.0f, timestamp);
    }

    private static float sanitize(float value, float min, float max) {
        if (!Float.isFinite(value)) {
            return 0.0f;
        }
        return Math.max(min, Math.min(max, value));
    }
}
