package net.vibrantblocks.mixin;

import net.minecraft.world.level.block.Block;
import net.vibrantblocks.compat.SodiumTintBridge;
import net.vibrantblocks.engine.VibrantBlocksController;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.model.color.ColorProviderRegistry", remap = false)
public abstract class SodiumColorProviderRegistryMixin {
    @Unique
    private static final Logger VIBRANTBLOCKS_LOG = LoggerFactory.getLogger("vibrantblocks");

    @Unique
    private static boolean vibrantblocks$logged;

    @Inject(method = "<init>", at = @At("TAIL"), remap = false, require = 0)
    private void vibrantblocks$wrapSodiumProviders(CallbackInfo ci) {
        int wrapped = SodiumTintBridge.wrapRegistry(
                this,
                block -> block instanceof Block b && VibrantBlocksController.isWaterOrBubbleBlock(b),
                block -> block instanceof Block b ? VibrantBlocksController.get().getActiveTintAdjustment(b) : null);
        if (!vibrantblocks$logged && wrapped > 0) {
            vibrantblocks$logged = true;
            VIBRANTBLOCKS_LOG.info("Hooked {} Sodium block color providers", wrapped);
        }
    }
}
