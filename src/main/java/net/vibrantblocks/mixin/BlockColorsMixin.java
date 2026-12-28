package net.vibrantblocks.mixin;

import net.minecraft.client.color.block.BlockColors;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.vibrantblocks.compat.BlockColorsAccess;
import net.vibrantblocks.engine.VibrantBlocksController;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

//? if >=26.1 {
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.properties.Property;
import org.spongepowered.asm.mixin.Unique;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
//?} else {
/*import net.minecraft.client.color.block.BlockColor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.IdMapper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;*/
//?}

@Mixin(BlockColors.class)
public abstract class BlockColorsMixin implements BlockColorsAccess {
    //? if >=26.1 {
    @Shadow
    @Final
    private Map<Block, List<BlockTintSource>> sources;

    @Unique
    private final Map<BlockTintSource, BlockTintSource> vibrantblocks$wrapperCache = new IdentityHashMap<>();

    @Override
    public boolean vibrantblocks$hasTint(Block block) {
        if (block == null) {
            return false;
        }
        List<BlockTintSource> list = this.sources.get(block);
        return list != null && !list.isEmpty();
    }

    @Inject(method = "getTintSource", at = @At("RETURN"), cancellable = true)
    private void vibrantblocks$wrapSingleTintSource(
            BlockState state,
            int tintIndex,
            CallbackInfoReturnable<BlockTintSource> cir) {
        BlockTintSource original = cir.getReturnValue();
        if (original == null || state == null) {
            return;
        }
        Block block = state.getBlock();
        if (VibrantBlocksController.isWaterBlock(block)) {
            return;
        }
        cir.setReturnValue(vibrantblocks$wrapSource(original));
    }

    @Inject(method = "getTintSources", at = @At("RETURN"), cancellable = true)
    private void vibrantblocks$wrapTintSources(
            BlockState state,
            CallbackInfoReturnable<List<BlockTintSource>> cir) {
        List<BlockTintSource> originals = cir.getReturnValue();
        if (originals == null || originals.isEmpty() || state == null) {
            return;
        }
        if (VibrantBlocksController.isWaterBlock(state.getBlock())) {
            return;
        }
        List<BlockTintSource> wrapped = new ArrayList<>(originals.size());
        boolean changed = false;
        for (BlockTintSource source : originals) {
            BlockTintSource delegate = vibrantblocks$wrapSource(source);
            wrapped.add(delegate);
            if (delegate != source) {
                changed = true;
            }
        }
        if (changed) {
            cir.setReturnValue(wrapped);
        }
    }

    @Unique
    private BlockTintSource vibrantblocks$wrapSource(BlockTintSource original) {
        if (original == null || original instanceof VibranceTintSource) {
            return original;
        }
        synchronized (vibrantblocks$wrapperCache) {
            return vibrantblocks$wrapperCache.computeIfAbsent(original, VibranceTintSource::new);
        }
    }

    @Unique
    private static final class VibranceTintSource implements BlockTintSource {
        private final BlockTintSource delegate;

        private VibranceTintSource(BlockTintSource delegate) {
            this.delegate = delegate;
        }

        @Override
        public int color(BlockState state) {
            int raw = delegate.color(state);
            return state == null ? raw : VibrantBlocksController.get().adjustBlockTint(state.getBlock(), raw);
        }

        @Override
        public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
            int raw = delegate.colorInWorld(state, level, pos);
            return state == null ? raw : VibrantBlocksController.get().adjustBlockTint(state.getBlock(), raw);
        }

        @Override
        public int colorAsTerrainParticle(BlockState state, BlockAndTintGetter level, BlockPos pos) {
            int raw = delegate.colorAsTerrainParticle(state, level, pos);
            return state == null ? raw : VibrantBlocksController.get().adjustBlockTint(state.getBlock(), raw);
        }

        @Override
        public Set<Property<?>> relevantProperties() {
            return delegate.relevantProperties();
        }
    }
    //?} else {
    /*@Shadow
    @Final
    private IdMapper<BlockColor> blockColors;

    @Override
    public boolean vibrantblocks$hasTint(Block block) {
        if (block == null) {
            return false;
        }
        int id = BuiltInRegistries.BLOCK.getId(block);
        return this.blockColors.byId(id) != null;
    }

    @Inject(
            method = "getColor(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;I)I",
            at = @At("RETURN"),
            cancellable = true)
    private void vibrantblocks$adjustTintColor(
            BlockState state,
            BlockAndTintGetter level,
            BlockPos pos,
            int tintIndex,
            CallbackInfoReturnable<Integer> cir) {
        if (state == null || VibrantBlocksController.isWaterBlock(state.getBlock())) {
            return;
        }
        int original = cir.getReturnValueI();
        if (original == -1) {
            return;
        }
        int adjusted = VibrantBlocksController.get().adjustBlockTint(state.getBlock(), original);
        if (adjusted != original) {
            cir.setReturnValue(adjusted);
        }
    }

    @Inject(
            method = "getColor(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)I",
            at = @At("RETURN"),
            cancellable = true)
    private void vibrantblocks$adjustMapTintColor(
            BlockState state,
            Level level,
            BlockPos pos,
            CallbackInfoReturnable<Integer> cir) {
        if (state == null || VibrantBlocksController.isWaterBlock(state.getBlock())) {
            return;
        }
        int original = cir.getReturnValueI();
        if (original == -1) {
            return;
        }
        int adjusted = VibrantBlocksController.get().adjustBlockTint(state.getBlock(), original);
        if (adjusted != original) {
            cir.setReturnValue(adjusted);
        }
    }*/
    //?}
}
