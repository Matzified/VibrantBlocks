package net.vibrantblocks.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ColorTransformTest {

    @Test
    void identityReturnsExactInput() {
        int argb = 0xCC91BD59;
        assertEquals(argb, ColorTransform.adjustArgb(argb, 0.0f, 0.0f));
        assertEquals(0x91BD59, ColorTransform.adjustRgb(0x91BD59, 0.0f, 0.0f));
        assertEquals(0xFF59BD91, ColorTransform.adjustAbgr(0xFF59BD91, 0.0f, 0.0f));
    }

    @Test
    void transparentPixelsStayUntouched() {
        int transparent = 0x00123456;
        assertEquals(transparent, ColorTransform.adjustArgb(transparent, 1.0f, 0.5f));
        assertEquals(transparent, ColorTransform.adjustAbgr(transparent, 1.0f, 0.5f));
    }

    @Test
    void preservesAlphaChannel() {
        int input = 0x7F91BD59;
        int out = ColorTransform.adjustArgb(input, 0.6f, 0.25f);
        assertEquals(0x7F000000, out & 0xFF000000);
    }

    @Test
    void pureGrayNeverGainsHueNoiseUnderSaturationBoost() {
        for (int g : new int[]{0, 64, 128, 200, 255}) {
            int rgb = (g << 16) | (g << 8) | g;
            int out = ColorTransform.adjustRgb(rgb, 1.0f, 0.0f);
            int r = (out >> 16) & 0xFF;
            int gr = (out >> 8) & 0xFF;
            int b = out & 0xFF;
            assertEquals(r, gr, "Gray must stay neutral green channel for g=" + g);
            assertEquals(gr, b, "Gray must stay neutral blue channel for g=" + g);
            assertEquals(g, r, "Gray luminance must stay unchanged for g=" + g);
        }
    }

    @Test
    void fullDesaturationProducesNeutralGray() {
        int out = ColorTransform.adjustRgb(0x91BD59, -1.0f, 0.0f);
        int r = (out >> 16) & 0xFF;
        int g = (out >> 8) & 0xFF;
        int b = out & 0xFF;
        assertEquals(r, g);
        assertEquals(g, b);
    }

    @Test
    void positiveSaturationAndLightnessBoostPlainsGrass() {
        int vanilla = 0x91BD59;
        int boosted = ColorTransform.adjustRgb(vanilla, 0.5f, 0.2f);
        float[] hslBefore = rgbToHsl(vanilla);
        float[] hslAfter = rgbToHsl(boosted);
        assertTrue(hslAfter[1] > hslBefore[1] + 0.1f, "Saturation should noticeably increase");
        assertTrue(hslAfter[2] > hslBefore[2] + 0.05f, "Lightness should noticeably increase");
        assertTrue(Math.abs(hslAfter[0] - hslBefore[0]) < 0.02f, "Hue should remain stable");
    }

    @Test
    void negativeLightnessDarkensWithoutFlippingHue() {
        int vanilla = 0x91BD59;
        int darker = ColorTransform.adjustRgb(vanilla, 0.0f, -0.4f);
        float[] hslBefore = rgbToHsl(vanilla);
        float[] hslAfter = rgbToHsl(darker);
        assertTrue(hslAfter[2] < hslBefore[2] - 0.15f);
        assertTrue(Math.abs(hslAfter[0] - hslBefore[0]) < 0.02f);
    }

    @Test
    void abgrArgbRoundTripAndAdjustDoNotSwapChannels() {
        int argb = 0xAA3366CC; // A=AA R=33 G=66 B=CC
        int abgr = ColorTransform.argbToAbgr(argb);
        assertEquals(0xAACC6633, abgr);
        assertEquals(argb, ColorTransform.abgrToArgb(abgr));

        int adjArgb = ColorTransform.adjustArgb(argb, 0.4f, 0.15f);
        int adjAbgr = ColorTransform.adjustAbgr(abgr, 0.4f, 0.15f);
        assertEquals(adjArgb, ColorTransform.abgrToArgb(adjAbgr));
    }

    private static float[] rgbToHsl(int rgb) {
        float r = ((rgb >> 16) & 0xFF) / 255.0f;
        float g = ((rgb >> 8) & 0xFF) / 255.0f;
        float b = (rgb & 0xFF) / 255.0f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float l = (max + min) * 0.5f;
        float d = max - min;
        float h = 0.0f;
        float s = 0.0f;
        if (d > 1e-6f) {
            s = l > 0.5f ? d / (2.0f - max - min) : d / (max + min);
            if (max == r) {
                h = ((g - b) / d + (g < b ? 6.0f : 0.0f)) / 6.0f;
            } else if (max == g) {
                h = ((b - r) / d + 2.0f) / 6.0f;
            } else {
                h = ((r - g) / d + 4.0f) / 6.0f;
            }
        }
        return new float[]{h, s, l};
    }
}
