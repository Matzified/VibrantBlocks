package net.vibrantblocks.mixin;

import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

//? if >=26.3 {
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;
//?} elif >=1.21.11 {
/*import com.mojang.blaze3d.buffers.GpuBuffer;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;*/
//?} else {
/*import net.minecraft.resources.ResourceLocation;*/
//?}

@Mixin(TextureAtlas.class)
public interface TextureAtlasAccessor {
    //? if >=1.21.11 {
    @Accessor("texturesByName")
    Map<Identifier, TextureAtlasSprite> vibrantblocks$getTexturesByName();

    @Accessor("sprites")
    List<TextureAtlasSprite> vibrantblocks$getSprites();

    @Accessor("animatedTexturesStates")
    List<SpriteContents.AnimationState> vibrantblocks$getAnimatedTextureStates();

    @Accessor("animatedTexturesStates")
    void vibrantblocks$setAnimatedTextureStates(List<SpriteContents.AnimationState> states);

    @Accessor("spriteUbos")
    GpuBuffer vibrantblocks$getSpriteUbos();

    @Accessor("spriteUbos")
    void vibrantblocks$setSpriteUbos(GpuBuffer buffer);

    @Accessor("maxMipLevel")
    int vibrantblocks$getMaxMipLevel();

    @Accessor("mipLevelCount")
    int vibrantblocks$getMipLevelCount();

    @Accessor("width")
    int vibrantblocks$getWidth();

    @Accessor("height")
    int vibrantblocks$getHeight();

    @Invoker("uploadInitialContents")
    void vibrantblocks$uploadInitialContents();

    @Invoker("uploadAnimationFrames")
    void vibrantblocks$uploadAnimationFrames();
    //?} else {
    /*@Accessor("texturesByName")
    Map<ResourceLocation, TextureAtlasSprite> vibrantblocks$getTexturesByName();*/
    //?}
}
