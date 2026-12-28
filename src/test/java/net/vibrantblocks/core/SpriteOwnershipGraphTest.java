package net.vibrantblocks.core;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SpriteOwnershipGraphTest {

    @Test
    void compositeBlocksExcludeBorrowedBaseSprites() {
        Map<String, Set<String>> sprites = new LinkedHashMap<>();
        sprites.put("minecraft:dirt", Set.of("minecraft:block/dirt"));
        sprites.put("minecraft:oak_planks", Set.of("minecraft:block/oak_planks"));
        sprites.put("minecraft:podzol", Set.of(
                "minecraft:block/podzol_top",
                "minecraft:block/podzol_side",
                "minecraft:block/dirt"));
        sprites.put("minecraft:bookshelf", Set.of(
                "minecraft:block/bookshelf",
                "minecraft:block/oak_planks"));
        sprites.put("minecraft:oak_stairs", Set.of("minecraft:block/oak_planks"));
        sprites.put("minecraft:oak_slab", Set.of("minecraft:block/oak_planks"));

        SpriteOwnershipGraph graph = SpriteOwnershipGraph.build(sprites, Set.of("minecraft:grass_block"));

        assertEquals(Set.of("minecraft:block/podzol_top", "minecraft:block/podzol_side"),
                graph.effectiveSprites("minecraft:podzol"));
        assertEquals(Set.of("minecraft:block/bookshelf"),
                graph.effectiveSprites("minecraft:bookshelf"));
        assertFalse(graph.isSharedTexture("minecraft:podzol"));
        assertFalse(graph.isSharedTexture("minecraft:bookshelf"));

        assertEquals(Set.of("minecraft:block/oak_planks"),
                graph.effectiveSprites("minecraft:oak_stairs"));
        assertTrue(graph.isSharedTexture("minecraft:oak_stairs"));
        assertTrue(graph.isSharedTexture("minecraft:oak_planks"));

        assertTrue(graph.effectiveSprites("minecraft:grass_block").isEmpty());
    }

    @Test
    void latestUpdatedEnabledAdjustmentWinsSharedSpriteConflict() {
        Map<String, Set<String>> sprites = new LinkedHashMap<>();
        sprites.put("minecraft:oak_planks", Set.of("minecraft:block/oak_planks"));
        sprites.put("minecraft:oak_stairs", Set.of("minecraft:block/oak_planks"));
        sprites.put("minecraft:stone", Set.of("minecraft:block/stone"));

        SpriteOwnershipGraph graph = SpriteOwnershipGraph.build(sprites, Set.of());

        Map<String, BlockAdjustment> rules = new LinkedHashMap<>();
        rules.put("minecraft:oak_planks", new BlockAdjustment(true, 0.2f, 0.1f, 100L));
        rules.put("minecraft:oak_stairs", new BlockAdjustment(true, 0.8f, 0.3f, 200L));
        rules.put("minecraft:stone", new BlockAdjustment(false, 0.9f, 0.4f, 300L));

        Map<String, BlockAdjustment> resolved = graph.resolveActiveSpriteAdjustments(true, rules);
        assertEquals(1, resolved.size());
        BlockAdjustment planksWinner = resolved.get("minecraft:block/oak_planks");
        assertNotNull(planksWinner);
        assertEquals(0.8f, planksWinner.saturation(), 1e-5f);
        assertEquals(0.3f, planksWinner.lightness(), 1e-5f);
        assertNull(resolved.get("minecraft:block/stone"));

        assertTrue(graph.resolveActiveSpriteAdjustments(false, rules).isEmpty());
    }

    @Test
    void identityAdjustmentDoesNotOverrideOlderActiveRuleOnSharedSprite() {
        Map<String, Set<String>> sprites = Map.of(
                "minecraft:oak_planks", Set.of("minecraft:block/oak_planks"),
                "minecraft:oak_slab", Set.of("minecraft:block/oak_planks"));
        SpriteOwnershipGraph graph = SpriteOwnershipGraph.build(sprites, Set.of());

        Map<String, BlockAdjustment> rules = new LinkedHashMap<>();
        rules.put("minecraft:oak_planks", new BlockAdjustment(true, 0.5f, 0.2f, 10L));
        rules.put("minecraft:oak_slab", new BlockAdjustment(true, 0.0f, 0.0f, 50L));

        Map<String, BlockAdjustment> resolved = graph.resolveActiveSpriteAdjustments(true, rules);
        assertEquals(0.5f, resolved.get("minecraft:block/oak_planks").saturation(), 1e-5f);
    }
}
