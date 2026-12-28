package net.vibrantblocks.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class VibrantBlocksConfigTest {

    @TempDir
    Path tempDir;

    @Test
    void saveAndLoadRoundTripPreservesUnknownIdsAndOrder() {
        Path file = tempDir.resolve("vibrantblocks.json");
        VibrantBlocksConfig cfg = new VibrantBlocksConfig();
        cfg.setEnabled(true);
        cfg.put("minecraft:grass_block", new BlockAdjustment(true, 0.35f, 0.2f, 10L));
        cfg.put("othermod:custom_crystal", new BlockAdjustment(false, -0.5f, 0.4f, 20L));
        cfg.save(file);

        VibrantBlocksConfig loaded = VibrantBlocksConfig.load(file);
        assertTrue(loaded.isEnabled());
        assertEquals(2, loaded.getBlocks().size());

        BlockAdjustment grass = loaded.getBlocks().get("minecraft:grass_block");
        assertNotNull(grass);
        assertTrue(grass.enabled());
        assertEquals(0.35f, grass.saturation(), 1e-4f);
        assertEquals(0.2f, grass.lightness(), 1e-4f);
        assertEquals(10L, grass.updatedAt());

        BlockAdjustment custom = loaded.getBlocks().get("othermod:custom_crystal");
        assertNotNull(custom);
        assertFalse(custom.enabled());
        assertEquals(-0.5f, custom.saturation(), 1e-4f);
        assertEquals(0.4f, custom.lightness(), 1e-4f);
        assertEquals(20L, custom.updatedAt());
    }

    @Test
    void corruptJsonFallsBackToEmptyDefault() throws Exception {
        Path file = tempDir.resolve("broken.json");
        Files.writeString(file, "{not valid json", StandardCharsets.UTF_8);

        VibrantBlocksConfig loaded = VibrantBlocksConfig.load(file);
        assertTrue(loaded.isEnabled());
        assertTrue(loaded.getBlocks().isEmpty());
    }

    @Test
    void outOfRangeValuesAreClampedAndNaNSanitized() throws Exception {
        Path file = tempDir.resolve("clamp.json");
        String json = """
                {
                  "version": 1,
                  "enabled": true,
                  "blocks": {
                    "minecraft:stone": { "enabled": true, "saturation": 9.5, "lightness": -4.2, "updatedAt": 5 },
                    "minecraft:dirt": { "enabled": true, "saturation": null, "lightness": 99, "updatedAt": -3 }
                  }
                }
                """;
        Files.writeString(file, json, StandardCharsets.UTF_8);

        VibrantBlocksConfig loaded = VibrantBlocksConfig.load(file);
        BlockAdjustment stone = loaded.getBlocks().get("minecraft:stone");
        assertEquals(1.0f, stone.saturation(), 1e-5f);
        assertEquals(-0.5f, stone.lightness(), 1e-5f);

        BlockAdjustment dirt = loaded.getBlocks().get("minecraft:dirt");
        assertEquals(0.0f, dirt.saturation(), 1e-5f);
        assertEquals(0.5f, dirt.lightness(), 1e-5f);
        assertEquals(0L, dirt.updatedAt());
    }

    @Test
    void resetBlockAndResetAllZeroValuesWithoutRemovingEntries() {
        VibrantBlocksConfig cfg = new VibrantBlocksConfig();
        cfg.put("minecraft:grass_block", new BlockAdjustment(true, 0.7f, 0.3f, 1L));
        cfg.put("minecraft:stone", new BlockAdjustment(false, -0.4f, 0.1f, 2L));

        cfg.resetBlock("minecraft:grass_block");
        BlockAdjustment grass = cfg.getBlocks().get("minecraft:grass_block");
        assertNotNull(grass);
        assertEquals(0.0f, grass.saturation(), 1e-5f);
        assertEquals(0.0f, grass.lightness(), 1e-5f);
        assertFalse(grass.isEffective());

        cfg.resetAll();
        BlockAdjustment stone = cfg.getBlocks().get("minecraft:stone");
        assertNotNull(stone);
        assertEquals(0.0f, stone.saturation(), 1e-5f);
        assertEquals(0.0f, stone.lightness(), 1e-5f);
        assertEquals(2, cfg.getBlocks().size());

        cfg.remove("minecraft:stone");
        assertEquals(1, cfg.getBlocks().size());
    }
}
