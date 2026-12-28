package net.vibrantblocks.mixin;

import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.vibrantblocks.engine.VibrantBlocksController;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TextureAtlas.class)
public abstract class TextureAtlasMixin {
    @Inject(method = "upload", at = @At("TAIL"))
    private void vibrantblocks$onAtlasUpload(SpriteLoader.Preparations preparations, CallbackInfo ci) {
        TextureAtlas self = (TextureAtlas) (Object) this;
        if (TextureAtlas.LOCATION_BLOCKS.equals(self.location())) {
            VibrantBlocksController.get().onBlockAtlasUploaded(self);
        }
    }
}
