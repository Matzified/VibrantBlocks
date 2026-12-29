package net.vibrantblocks.engine;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.vibrantblocks.compat.VbCompat;
import net.vibrantblocks.core.BlockAdjustment;
import net.vibrantblocks.core.ColorTransform;
import net.vibrantblocks.core.SpriteOwnershipGraph;
import net.vibrantblocks.core.VibrantBlocksConfig;

import java.nio.file.Path;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Coordinates config persistence, fast runtime tint lookup, sprite ownership discovery,
 * live texture atlas updates, and debounced chunk refreshes.
 */
public final class VibrantBlocksController {
    private static final long DRAG_DEBOUNCE_NANOS = 120_000_000L; // 120 ms
    private static final VibrantBlocksController INSTANCE = new VibrantBlocksController();

    private final Path configPath;
    private final TextureVibranceEngine textureEngine = new TextureVibranceEngine();

    private VibrantBlocksConfig config = new VibrantBlocksConfig();
    private volatile Map<Block, BlockAdjustment> activeTints = Map.of();
    private volatile BlockAdjustment activeWaterTint;

    private SpriteOwnershipGraph ownershipGraph = SpriteOwnershipGraph.empty();
    private Set<String> tintedBlockIds = Set.of();
    private BlockCatalog catalog = BlockCatalog.empty();

    private boolean initialized;
    private boolean indexDirty = true;
    private boolean texturesDirty;
    private boolean chunksDirty;
    private boolean saveDirty;
    private long nextApplyNanos;

    private VibrantBlocksController() {
        Path dir;
        try {
            dir = FabricLoader.getInstance().getConfigDir();
        } catch (Throwable ignored) {
            dir = Path.of("config");
        }
        this.configPath = dir.resolve("vibrantblocks.json");
    }

    public static VibrantBlocksController get() {
        return INSTANCE;
    }

    public static boolean isWaterBlock(Block block) {
        return block == Blocks.WATER;
    }

    public static boolean isWaterOrBubbleBlock(Block block) {
        return block == Blocks.WATER || block == Blocks.BUBBLE_COLUMN;
    }

    public BlockAdjustment getActiveTintAdjustment(Block block) {
        return block == null ? null : activeTints.get(block);
    }

    public void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        config = VibrantBlocksConfig.load(configPath);
        rebuildActiveTintMap();
        indexDirty = true;
        texturesDirty = true;
    }

    public VibrantBlocksConfig config() {
        return config;
    }

    public boolean isGlobalEnabled() {
        return config.isEnabled();
    }

    public BlockCatalog catalog() {
        ensureIndexReady();
        return catalog;
    }

    public SpriteOwnershipGraph ownership() {
        ensureIndexReady();
        return ownershipGraph;
    }

    public boolean isTintedBlock(String blockId) {
        ensureIndexReady();
        return tintedBlockIds.contains(blockId);
    }

    public int adjustBlockTint(Block block, int originalRgb) {
        if (block == null || originalRgb == -1) {
            return originalRgb;
        }
        BlockAdjustment adj = activeTints.get(block);
        if (adj == null || !adj.isEffective()) {
            return originalRgb;
        }
        return ColorTransform.adjustRgb(originalRgb, adj.saturation(), adj.lightness());
    }

    public int adjustWaterColor(int originalRgb) {
        BlockAdjustment adj = activeWaterTint;
        if (adj == null || !adj.isEffective()) {
            return originalRgb;
        }
        return ColorTransform.adjustRgb(originalRgb, adj.saturation(), adj.lightness());
    }

    public void onBlockAtlasUploaded(TextureAtlas atlas) {
        textureEngine.onAtlasReloaded(atlas);
        indexDirty = true;
        texturesDirty = true;
        chunksDirty = true;
        nextApplyNanos = 0L;
    }

    public void tick() {
        if (!initialized) {
            init();
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getModelManager() == null) {
            return;
        }
        if (indexDirty && textureEngine.hasAtlas()) {
            ensureIndexReady();
        }
        if (!texturesDirty && !chunksDirty) {
            return;
        }
        if (nextApplyNanos > 0L && System.nanoTime() < nextApplyNanos) {
            return;
        }
        flushPendingVisualUpdates(mc);
    }

    public void addBlock(String blockId) {
        if (blockId == null || blockId.isBlank() || config.get(blockId) != null) {
            return;
        }
        config.put(blockId, BlockAdjustment.neutral(config.nextSequence()));
        markSaveDirty();
    }

    public void setGlobalEnabled(boolean enabled) {
        if (config.isEnabled() == enabled) {
            return;
        }
        config.setEnabled(enabled);
        applyChange(true, true, true);
    }

    public void setBlockEnabled(String blockId, boolean enabled) {
        BlockAdjustment existing = config.get(blockId);
        if (existing == null || existing.enabled() == enabled) {
            return;
        }
        config.put(blockId, existing.withEnabled(enabled, config.nextSequence()));
        boolean tinted = tintedBlockIds.contains(blockId);
        applyChange(!tinted, tinted, true);
    }

    public void updateBlockValues(String blockId, float saturation, float lightness, boolean immediate) {
        BlockAdjustment existing = config.get(blockId);
        if (existing == null) {
            return;
        }
        BlockAdjustment updated = existing.withValues(saturation, lightness, config.nextSequence());
        config.put(blockId, updated);
        boolean tinted = tintedBlockIds.contains(blockId);
        applyChange(!tinted, tinted, immediate);
    }

    public void resetBlock(String blockId) {
        if (config.get(blockId) == null) {
            return;
        }
        config.resetBlock(blockId);
        boolean tinted = tintedBlockIds.contains(blockId);
        applyChange(!tinted, tinted, true);
    }

    public void resetAll() {
        config.resetAll();
        applyChange(true, true, true);
    }

    public void removeBlock(String blockId) {
        if (config.get(blockId) == null) {
            return;
        }
        boolean tinted = tintedBlockIds.contains(blockId);
        config.remove(blockId);
        applyChange(!tinted, tinted, true);
    }

    public void flushAndSave() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && (texturesDirty || chunksDirty)) {
            flushPendingVisualUpdates(mc);
        }
        saveIfDirty();
    }

    public void saveIfDirty() {
        if (saveDirty) {
            saveDirty = false;
            config.save(configPath);
        }
    }

    private void markSaveDirty() {
        saveDirty = true;
    }

    private void applyChange(boolean affectsTextures, boolean affectsTints, boolean immediate) {
        rebuildActiveTintMap();
        markSaveDirty();
        if (affectsTextures) {
            texturesDirty = true;
        }
        if (affectsTints) {
            chunksDirty = true;
        }
        if (immediate) {
            nextApplyNanos = 0L;
            Minecraft mc = Minecraft.getInstance();
            if (mc != null) {
                flushPendingVisualUpdates(mc);
            }
        } else {
            nextApplyNanos = System.nanoTime() + DRAG_DEBOUNCE_NANOS;
        }
    }

    private void flushPendingVisualUpdates(Minecraft mc) {
        nextApplyNanos = 0L;
        if (indexDirty && textureEngine.hasAtlas()) {
            ensureIndexReady();
        }
        if (texturesDirty && textureEngine.hasAtlas()) {
            texturesDirty = false;
            Map<String, BlockAdjustment> activeSprites = ownershipGraph.resolveActiveSpriteAdjustments(
                    config.isEnabled(), config.getBlocks());
            textureEngine.apply(activeSprites);
        }
        if (chunksDirty) {
            chunksDirty = false;
            VbCompat.rebuildWorldChunks(mc);
        }
    }

    private void ensureIndexReady() {
        if (!indexDirty) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getBlockColors() == null || mc.getModelManager() == null) {
            return;
        }
        indexDirty = false;
        VbCompat.DiscoveryResult discovered = VbCompat.discoverBlocks(mc);
        tintedBlockIds = Collections.unmodifiableSet(new HashSet<>(discovered.tintedBlockIds()));
        ownershipGraph = SpriteOwnershipGraph.build(discovered.untintedSpritesByBlock(), tintedBlockIds);
        catalog = BlockCatalog.build(ownershipGraph, tintedBlockIds);
        rebuildActiveTintMap();
    }

    private void rebuildActiveTintMap() {
        if (!config.isEnabled()) {
            activeTints = Map.of();
            activeWaterTint = null;
            return;
        }
        IdentityHashMap<Block, BlockAdjustment> map = new IdentityHashMap<>();
        BlockAdjustment water = null;
        for (Map.Entry<String, BlockAdjustment> entry : config.getBlocks().entrySet()) {
            BlockAdjustment adj = entry.getValue();
            if (adj == null || !adj.isEffective()) {
                continue;
            }
            if ("minecraft:water".equals(entry.getKey())) {
                water = adj;
                continue;
            }
            Block block = VbCompat.lookupBlock(entry.getKey());
            if (block != null) {
                map.put(block, adj);
            }
        }
        activeTints = map;
        activeWaterTint = water;
    }
}
