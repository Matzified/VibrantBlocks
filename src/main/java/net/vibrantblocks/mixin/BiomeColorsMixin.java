package net.vibrantblocks.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.BiomeColors;
//? if >=26.1 {
import net.minecraft.client.renderer.block.BlockAndTintGetter;
//?} else {
/*import net.minecraft.world.level.BlockAndTintGetter;*/
//?}
import net.vibrantblocks.engine.VibrantBlocksController;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BiomeColors.class)
public abstract class BiomeColorsMixin {
    @Inject(method = "getAverageWaterColor", at = @At("RETURN"), cancellable = true)
    private static void vibrantblocks$tintWater(
            BlockAndTintGetter level,
            BlockPos pos,
            CallbackInfoReturnable<Integer> cir) {
        int original = cir.getReturnValueI();
        int adjusted = VibrantBlocksController.get().adjustWaterColor(original);
        if (adjusted != original) {
            cir.setReturnValue(adjusted);
        }
    }
}
