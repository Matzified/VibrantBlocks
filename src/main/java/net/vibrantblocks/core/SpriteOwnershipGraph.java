package net.vibrantblocks.core;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Resolves which block-atlas sprites each untinted block owns while preventing
 * composite blocks (e.g. podzol, bookshelf) from bleeding onto borrowed base sprites
 * (e.g. dirt, oak_planks).
 */
public final class SpriteOwnershipGraph {
    private final Map<String, Set<String>> effectiveSpritesByBlock;
    private final Set<String> sharedTextureBlocks;

    private SpriteOwnershipGraph(
            Map<String, Set<String>> effectiveSpritesByBlock,
            Set<String> sharedTextureBlocks) {
        this.effectiveSpritesByBlock = effectiveSpritesByBlock;
        this.sharedTextureBlocks = sharedTextureBlocks;
    }

    public static SpriteOwnershipGraph empty() {
        return new SpriteOwnershipGraph(Map.of(), Set.of());
    }

    public static SpriteOwnershipGraph build(
            Map<String, Set<String>> rawUntintedSpritesByBlock,
            Set<String> tintedBlocks) {
        Set<String> baseSprites = new HashSet<>();
        for (Map.Entry<String, Set<String>> entry : rawUntintedSpritesByBlock.entrySet()) {
            String blockId = entry.getKey();
            if (tintedBlocks.contains(blockId)) {
                continue;
            }
            Set<String> sprites = entry.getValue();
            if (sprites != null && sprites.size() == 1) {
                baseSprites.add(sprites.iterator().next());
            }
        }

        Map<String, Set<String>> effective = new LinkedHashMap<>();
        Map<String, Set<String>> blocksPerSprite = new HashMap<>();

        for (Map.Entry<String, Set<String>> entry : rawUntintedSpritesByBlock.entrySet()) {
            String blockId = entry.getKey();
            if (tintedBlocks.contains(blockId)) {
                continue;
            }
            Set<String> raw = entry.getValue();
            if (raw == null || raw.isEmpty()) {
                continue;
            }

            Set<String> dedicated = new LinkedHashSet<>();
            for (String spriteId : raw) {
                if (!baseSprites.contains(spriteId)) {
                    dedicated.add(spriteId);
                }
            }

            Set<String> chosen = dedicated.isEmpty() ? new LinkedHashSet<>(raw) : dedicated;
            effective.put(blockId, Collections.unmodifiableSet(chosen));
            for (String spriteId : chosen) {
                blocksPerSprite.computeIfAbsent(spriteId, ignored -> new HashSet<>()).add(blockId);
            }
        }

        Set<String> shared = new HashSet<>();
        for (Map.Entry<String, Set<String>> entry : effective.entrySet()) {
            for (String spriteId : entry.getValue()) {
                Set<String> owners = blocksPerSprite.get(spriteId);
                if (owners != null && owners.size() > 1) {
                    shared.add(entry.getKey());
                    break;
                }
            }
        }

        return new SpriteOwnershipGraph(
                Collections.unmodifiableMap(effective),
                Collections.unmodifiableSet(shared));
    }

    public Set<String> effectiveSprites(String blockId) {
        Set<String> found = effectiveSpritesByBlock.get(blockId);
        return found != null ? found : Set.of();
    }

    public boolean isSharedTexture(String blockId) {
        return sharedTextureBlocks.contains(blockId);
    }

    public boolean hasUntintedSprites(String blockId) {
        return effectiveSpritesByBlock.containsKey(blockId);
    }

    public Map<String, BlockAdjustment> resolveActiveSpriteAdjustments(
            boolean globalEnabled,
            Map<String, BlockAdjustment> rules) {
        if (!globalEnabled || rules == null || rules.isEmpty()) {
            return Map.of();
        }
        Map<String, BlockAdjustment> winners = new HashMap<>();
        for (Map.Entry<String, BlockAdjustment> entry : rules.entrySet()) {
            BlockAdjustment adj = entry.getValue();
            if (adj == null || !adj.isEffective()) {
                continue;
            }
            Set<String> sprites = effectiveSpritesByBlock.get(entry.getKey());
            if (sprites == null || sprites.isEmpty()) {
                continue;
            }
            for (String spriteId : sprites) {
                BlockAdjustment current = winners.get(spriteId);
                if (current == null || adj.updatedAt() >= current.updatedAt()) {
                    winners.put(spriteId, adj);
                }
            }
        }
        return winners;
    }
}
