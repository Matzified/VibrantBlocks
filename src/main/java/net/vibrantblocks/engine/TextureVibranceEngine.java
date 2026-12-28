package net.vibrantblocks.engine;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.vibrantblocks.compat.VbCompat;
import net.vibrantblocks.core.BlockAdjustment;
import net.vibrantblocks.core.ColorTransform;
import net.vibrantblocks.mixin.SpriteContentsAccessor;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

//? if >=26.3 {
import com.google.common.collect.ImmutableList;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import net.minecraft.util.Mth;
import net.vibrantblocks.mixin.TextureAtlasAccessor;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.List;
//?} elif >=1.21.11 {
/*import com.google.common.collect.ImmutableList;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.util.Mth;
import net.vibrantblocks.mixin.TextureAtlasAccessor;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.List;*/
//?}

/**
 * Updates block atlas sprites from snapshotted base pixels so changes are reversible.
 */
public final class TextureVibranceEngine {
    private record OriginalPixels(int width, int height, int[] argb) {
    }

    private TextureAtlas atlas;
    private final Map<String, OriginalPixels> snapshots = new HashMap<>();
    private final Map<String, BlockAdjustment> applied = new HashMap<>();

    public boolean hasAtlas() {
        return atlas != null;
    }

    public void onAtlasReloaded(TextureAtlas newAtlas) {
        this.atlas = newAtlas;
        this.snapshots.clear();
        this.applied.clear();
    }

    public void apply(Map<String, BlockAdjustment> targetAdjustments) {
        if (atlas == null) {
            return;
        }
        Set<String> allTouched = new HashSet<>(applied.keySet());
        allTouched.addAll(targetAdjustments.keySet());
        if (allTouched.isEmpty()) {
            return;
        }

        boolean anyStaticChanged = false;
        boolean anyAnimatedChanged = false;

        for (String spriteId : allTouched) {
            BlockAdjustment prev = applied.get(spriteId);
            BlockAdjustment next = targetAdjustments.get(spriteId);
            if (sameEffect(prev, next)) {
                continue;
            }
            TextureAtlasSprite sprite = VbCompat.findSprite(atlas, spriteId);
            if (sprite == null || sprite.contents() == null) {
                continue;
            }
            SpriteContents contents = sprite.contents();
            OriginalPixels original = snapshotIfAbsent(spriteId, contents);
            if (original == null) {
                continue;
            }

            float sat = next != null ? next.saturation() : 0.0f;
            float light = next != null ? next.lightness() : 0.0f;
            boolean restoreOnly = next == null || !next.isEffective();

            rewriteMipChain(contents, original, restoreOnly ? 0.0f : sat, restoreOnly ? 0.0f : light);

            if (restoreOnly) {
                applied.remove(spriteId);
            } else {
                applied.put(spriteId, next);
            }

            //? if >=1.21.11 {
            if (contents.isAnimated()) {
                anyAnimatedChanged = true;
            } else {
                anyStaticChanged = true;
            }
            //?} else {
            /*VbCompat.uploadStaticSpriteLegacy(atlas, sprite);
            anyStaticChanged = true;*/
            //?}
        }

        //? if >=1.21.11 {
        if (anyStaticChanged || anyAnimatedChanged) {
            uploadModernAtlas(anyStaticChanged, anyAnimatedChanged);
        }
        //?}
    }

    private OriginalPixels snapshotIfAbsent(String spriteId, SpriteContents contents) {
        OriginalPixels cached = snapshots.get(spriteId);
        if (cached != null) {
            return cached;
        }
        NativeImage[] mips = ((SpriteContentsAccessor) contents).vibrantblocks$getByMipLevel();
        if (mips == null || mips.length == 0 || mips[0] == null || VbCompat.isImageClosed(mips[0])) {
            return null;
        }
        NativeImage base = mips[0];
        int w = base.getWidth();
        int h = base.getHeight();
        int[] pixels = new int[w * h];
        for (int y = 0; y < h; y++) {
            int row = y * w;
            for (int x = 0; x < w; x++) {
                pixels[row + x] = VbCompat.readPixelArgb(base, x, y);
            }
        }
        OriginalPixels snap = new OriginalPixels(w, h, pixels);
        snapshots.put(spriteId, snap);
        return snap;
    }

    private void rewriteMipChain(SpriteContents contents, OriginalPixels original, float sat, float light) {
        SpriteContentsAccessor accessor = (SpriteContentsAccessor) contents;
        NativeImage[] oldMips = accessor.vibrantblocks$getByMipLevel();
        if (oldMips == null || oldMips.length == 0 || oldMips[0] == null || VbCompat.isImageClosed(oldMips[0])) {
            return;
        }
        int mipLevels = oldMips.length - 1;
        NativeImage base = oldMips[0];
        if (base.getWidth() != original.width() || base.getHeight() != original.height()) {
            return;
        }

        for (int i = 1; i < oldMips.length; i++) {
            if (oldMips[i] != null && !VbCompat.isImageClosed(oldMips[i])) {
                oldMips[i].close();
            }
        }

        int w = original.width();
        int h = original.height();
        int[] src = original.argb();
        for (int y = 0; y < h; y++) {
            int row = y * w;
            for (int x = 0; x < w; x++) {
                int argb = src[row + x];
                int out = ColorTransform.adjustArgb(argb, sat, light);
                VbCompat.writePixelArgb(base, x, y, out);
            }
        }

        // Pass length-1 array so MipmapGenerator runs cleanly and generates fresh levels 0..mipLevels.
        accessor.vibrantblocks$setByMipLevel(new NativeImage[]{base});
        if (mipLevels > 0) {
            contents.increaseMipLevel(mipLevels);
        }
    }

    private static boolean sameEffect(BlockAdjustment a, BlockAdjustment b) {
        boolean ea = a != null && a.isEffective();
        boolean eb = b != null && b.isEffective();
        if (!ea && !eb) {
            return true;
        }
        if (ea != eb) {
            return false;
        }
        return Math.abs(a.saturation() - b.saturation()) <= 1.0e-4f
                && Math.abs(a.lightness() - b.lightness()) <= 1.0e-4f;
    }

    //? if >=1.21.11 {
    private void uploadModernAtlas(boolean staticChanged, boolean animatedChanged) {
        TextureAtlasAccessor accessor = (TextureAtlasAccessor) atlas;
        if (staticChanged) {
            accessor.vibrantblocks$uploadInitialContents();
        }
        if (animatedChanged) {
            rebuildAnimatedStates(accessor);
            accessor.vibrantblocks$uploadAnimationFrames();
        }
    }

    private void rebuildAnimatedStates(TextureAtlasAccessor accessor) {
        List<SpriteContents.AnimationState> oldStates = accessor.vibrantblocks$getAnimatedTextureStates();
        if (oldStates != null) {
            for (SpriteContents.AnimationState state : oldStates) {
                if (state != null) {
                    state.close();
                }
            }
        }
        GpuBuffer oldBuffer = accessor.vibrantblocks$getSpriteUbos();
        if (oldBuffer != null) {
            oldBuffer.close();
            accessor.vibrantblocks$setSpriteUbos(null);
        }

        List<TextureAtlasSprite> sprites = accessor.vibrantblocks$getSprites();
        int animatedCount = 0;
        for (TextureAtlasSprite sprite : sprites) {
            if (sprite.contents() != null && sprite.contents().isAnimated()) {
                animatedCount++;
            }
        }
        if (animatedCount == 0) {
            accessor.vibrantblocks$setAnimatedTextureStates(List.of());
            return;
        }

        var device = RenderSystem.getDevice();
        //? if >=26.2 {
        int align = device.getDeviceInfo().limits().minUniformOffsetAlignment();
        //?} else {
        /*int align = device.getUniformOffsetAlignment();*/
        //?}
        int uboStride = Mth.roundToward(SpriteContents.UBO_SIZE, align);
        int mipLevelCount = accessor.vibrantblocks$getMipLevelCount();
        int maxMipLevel = accessor.vibrantblocks$getMaxMipLevel();
        int width = accessor.vibrantblocks$getWidth();
        int height = accessor.vibrantblocks$getHeight();
        int spriteStride = uboStride * mipLevelCount;

        ByteBuffer raw = MemoryUtil.memAlloc(animatedCount * spriteStride);
        try {
            int idx = 0;
            for (TextureAtlasSprite sprite : sprites) {
                if (sprite.contents() != null && sprite.contents().isAnimated()) {
                    sprite.uploadSpriteUbo(raw, idx * spriteStride, maxMipLevel, width, height, uboStride);
                    idx++;
                }
            }
            GpuBuffer uboBuffer = device.createBuffer(
                    () -> "VibrantBlocks Sprite UBOs",
                    GpuBuffer.USAGE_UNIFORM,
                    raw);
            accessor.vibrantblocks$setSpriteUbos(uboBuffer);

            ImmutableList.Builder<SpriteContents.AnimationState> builder = ImmutableList.builder();
            idx = 0;
            for (TextureAtlasSprite sprite : sprites) {
                if (sprite.contents() != null && sprite.contents().isAnimated()) {
                    SpriteContents.AnimationState state = sprite.createAnimationState(
                            uboBuffer.slice((long) idx * spriteStride, spriteStride),
                            uboStride);
                    idx++;
                    if (state != null) {
                        builder.add(state);
                    }
                }
            }
            accessor.vibrantblocks$setAnimatedTextureStates(builder.build());
        } finally {
            MemoryUtil.memFree(raw);
        }
    }
    //?}
}
