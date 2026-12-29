package net.vibrantblocks.compat;

import net.vibrantblocks.core.BlockAdjustment;
import net.vibrantblocks.core.ColorTransform;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SodiumTintBridgeTest {

    public interface FakeColorProvider {
        void getColors(Object slice, Object pos, Object mutable, Object state, Object quad, int[] colors, boolean smooth);
    }

    @Test
    void wrapsProviderAndTransformsArgbColors() {
        Map<Object, Object> map = new HashMap<>();
        String grass = "grass_block";
        String water = "water";
        FakeColorProvider grassProvider = (s, p, m, st, q, out, smooth) -> Arrays.fill(out, 0xFF91BD59);
        FakeColorProvider waterProvider = (s, p, m, st, q, out, smooth) -> Arrays.fill(out, 0xFF3F76E4);
        map.put(grass, grassProvider);
        map.put(water, waterProvider);

        BlockAdjustment adj = new BlockAdjustment(true, 0.234f, -0.1509f, 1L);
        int wrapped = SodiumTintBridge.wrapProviderMap(
                map,
                FakeColorProvider.class,
                b -> water.equals(b),
                b -> grass.equals(b) ? adj : null);

        assertEquals(1, wrapped);
        assertSame(waterProvider, map.get(water));

        int[] out = new int[4];
        ((FakeColorProvider) map.get(grass)).getColors(null, null, null, null, null, out, true);
        int expected = ColorTransform.adjustArgb(0xFF91BD59, 0.234f, -0.1509f);
        for (int c : out) {
            assertEquals(expected, c);
        }

        // Calling wrap again does not double-wrap.
        assertEquals(0, SodiumTintBridge.wrapProviderMap(
                map,
                FakeColorProvider.class,
                b -> water.equals(b),
                b -> grass.equals(b) ? adj : null));
    }

    @Test
    void skipsUntintedSentinelValue() {
        Map<Object, Object> map = new HashMap<>();
        String grass = "grass_block";
        map.put(grass, (FakeColorProvider) (s, p, m, st, q, out, smooth) -> Arrays.fill(out, -1));

        BlockAdjustment adj = new BlockAdjustment(true, 0.5f, -0.3f, 1L);
        SodiumTintBridge.wrapProviderMap(map, FakeColorProvider.class, b -> false, b -> adj);

        int[] out = new int[4];
        ((FakeColorProvider) map.get(grass)).getColors(null, null, null, null, null, out, false);
        for (int c : out) {
            assertEquals(-1, c);
        }
    }
}
