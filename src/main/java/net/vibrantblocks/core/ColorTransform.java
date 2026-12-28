package net.vibrantblocks.core;

/**
 * HSL saturation and lightness helpers for packed RGB, ARGB, and ABGR colors.
 */
public final class ColorTransform {
    private static final float EPSILON = 1.0e-5f;

    private ColorTransform() {
    }

    public static int argbToAbgr(int argb) {
        int a = argb & 0xFF000000;
        int r = (argb >> 16) & 0xFF;
        int g = argb & 0x0000FF00;
        int b = argb & 0xFF;
        return a | (b << 16) | g | r;
    }

    public static int abgrToArgb(int abgr) {
        return argbToAbgr(abgr);
    }

    public static int adjustRgb(int rgb, float saturation, float lightness) {
        if (Math.abs(saturation) <= EPSILON && Math.abs(lightness) <= EPSILON) {
            return rgb & 0x00FFFFFF;
        }
        return adjustOpaqueRgb(rgb & 0x00FFFFFF, clampSat(saturation), clampLight(lightness));
    }

    public static int adjustArgb(int argb, float saturation, float lightness) {
        int alpha = argb & 0xFF000000;
        if (alpha == 0) {
            return argb;
        }
        if (Math.abs(saturation) <= EPSILON && Math.abs(lightness) <= EPSILON) {
            return argb;
        }
        return alpha | adjustOpaqueRgb(argb & 0x00FFFFFF, clampSat(saturation), clampLight(lightness));
    }

    public static int adjustAbgr(int abgr, float saturation, float lightness) {
        int alpha = abgr & 0xFF000000;
        if (alpha == 0) {
            return abgr;
        }
        if (Math.abs(saturation) <= EPSILON && Math.abs(lightness) <= EPSILON) {
            return abgr;
        }
        int r = abgr & 0xFF;
        int g = (abgr >> 8) & 0xFF;
        int b = (abgr >> 16) & 0xFF;
        int outRgb = adjustOpaqueRgb((r << 16) | (g << 8) | b, clampSat(saturation), clampLight(lightness));
        int outR = (outRgb >> 16) & 0xFF;
        int outG = (outRgb >> 8) & 0xFF;
        int outB = outRgb & 0xFF;
        return alpha | (outB << 16) | (outG << 8) | outR;
    }

    private static int adjustOpaqueRgb(int rgb, float satDelta, float lightDelta) {
        float r = ((rgb >> 16) & 0xFF) / 255.0f;
        float g = ((rgb >> 8) & 0xFF) / 255.0f;
        float b = (rgb & 0xFF) / 255.0f;

        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float l = (max + min) * 0.5f;
        float d = max - min;

        float h = 0.0f;
        float s = 0.0f;
        if (d > 1.0e-6f) {
            s = l > 0.5f ? d / (2.0f - max - min) : d / (max + min);
            if (max == r) {
                h = ((g - b) / d + (g < b ? 6.0f : 0.0f)) / 6.0f;
            } else if (max == g) {
                h = ((b - r) / d + 2.0f) / 6.0f;
            } else {
                h = ((r - g) / d + 4.0f) / 6.0f;
            }
        }

        if (satDelta > 0.0f) {
            if (s > 1.0e-5f) {
                s = s + (1.0f - s) * satDelta;
            }
        } else if (satDelta < 0.0f) {
            s = s * (1.0f + satDelta);
        }

        if (lightDelta > 0.0f) {
            l = l + (1.0f - l) * (lightDelta * 1.1f);
        } else if (lightDelta < 0.0f) {
            l = l * (1.0f + lightDelta * 1.5f);
        }

        s = clamp01(s);
        l = clamp01(l);

        int outR;
        int outG;
        int outB;
        if (s <= 1.0e-6f) {
            int gray = toByte(l);
            outR = gray;
            outG = gray;
            outB = gray;
        } else {
            float q = l < 0.5f ? l * (1.0f + s) : l + s - l * s;
            float p = 2.0f * l - q;
            outR = toByte(hueToRgb(p, q, h + 1.0f / 3.0f));
            outG = toByte(hueToRgb(p, q, h));
            outB = toByte(hueToRgb(p, q, h - 1.0f / 3.0f));
        }

        return (outR << 16) | (outG << 8) | outB;
    }

    private static float hueToRgb(float p, float q, float t) {
        if (t < 0.0f) {
            t += 1.0f;
        }
        if (t > 1.0f) {
            t -= 1.0f;
        }
        if (t < 1.0f / 6.0f) {
            return p + (q - p) * 6.0f * t;
        }
        if (t < 0.5f) {
            return q;
        }
        if (t < 2.0f / 3.0f) {
            return p + (q - p) * (2.0f / 3.0f - t) * 6.0f;
        }
        return p;
    }

    private static float clampSat(float v) {
        if (!Float.isFinite(v)) {
            return 0.0f;
        }
        return Math.max(BlockAdjustment.MIN_SATURATION, Math.min(BlockAdjustment.MAX_SATURATION, v));
    }

    private static float clampLight(float v) {
        if (!Float.isFinite(v)) {
            return 0.0f;
        }
        return Math.max(BlockAdjustment.MIN_LIGHTNESS, Math.min(BlockAdjustment.MAX_LIGHTNESS, v));
    }

    private static float clamp01(float v) {
        return Math.max(0.0f, Math.min(1.0f, v));
    }

    private static int toByte(float v) {
        return Math.max(0, Math.min(255, Math.round(v * 255.0f)));
    }
}
