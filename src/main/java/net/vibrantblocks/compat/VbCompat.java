package net.vibrantblocks.compat;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.vibrantblocks.core.ColorTransform;
import net.vibrantblocks.mixin.TextureAtlasAccessor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

//? if >=26.1 {
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.block.FluidStateModelSet;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.resources.Identifier;
//?} elif >=1.21.11 {
/*import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.resources.Identifier;*/
//?} elif >=1.21.9 {
/*import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.resources.ResourceLocation;*/
//?} elif >=1.21.5 {
/*import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.resources.ResourceLocation;*/
//?} else {
/*import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;*/
//?}

/**
 * Isolates Minecraft 1.21 through 26.4 API differences in one place.
 */
public final class VbCompat {
    private static final int MAX_STATES_PER_BLOCK = 12;
    private static final Direction[] QUERY_DIRECTIONS = {
            null,
            Direction.UP,
            Direction.DOWN,
            Direction.NORTH,
            Direction.SOUTH,
            Direction.EAST,
            Direction.WEST
    };

    public record DiscoveryResult(
            Set<String> tintedBlockIds,
            Map<String, Set<String>> untintedSpritesByBlock) {
    }

    private VbCompat() {
    }

    public static KeyMapping registerOpenMenuKey() {
        //? if >=26.3 {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("vibrantblocks", "general"));
        return KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.vibrantblocks.open_menu",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_V,
                category));
        //?} elif >=26.1 {
        /*KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("vibrantblocks", "general"));
        return KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.vibrantblocks.open_menu",
                InputConstants.Type.KEYSYM,
                InputConstants.KEY_V,
                category));*/
        //?} elif >=1.21.11 {
        /*KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("vibrantblocks", "general"));
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.vibrantblocks.open_menu",
                InputConstants.Type.KEYSYM,
                InputConstants.KEY_V,
                category));*/
        //?} elif >=1.21.9 {
        /*KeyMapping.Category category = KeyMapping.Category.register(
                ResourceLocation.fromNamespaceAndPath("vibrantblocks", "general"));
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.vibrantblocks.open_menu",
                InputConstants.Type.KEYSYM,
                InputConstants.KEY_V,
                category));*/
        //?} else {
        /*return KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.vibrantblocks.open_menu",
                InputConstants.Type.KEYSYM,
                InputConstants.KEY_V,
                "category.vibrantblocks.general"));*/
        //?}
    }

    public static String blockId(Block block) {
        if (block == null) {
            return null;
        }
        return BuiltInRegistries.BLOCK.getKey(block).toString();
    }

    public static Block lookupBlock(String rawId) {
        if (rawId == null || rawId.isBlank()) {
            return null;
        }
        //? if >=1.21.11 {
        Identifier id = Identifier.tryParse(rawId);
        if (id == null || !BuiltInRegistries.BLOCK.containsKey(id)) {
            return null;
        }
        return BuiltInRegistries.BLOCK.getValue(id);
        //?} elif >=1.21.2 {
        /*ResourceLocation id = ResourceLocation.tryParse(rawId);
        if (id == null || !BuiltInRegistries.BLOCK.containsKey(id)) {
            return null;
        }
        return BuiltInRegistries.BLOCK.getValue(id);*/
        //?} else {
        /*ResourceLocation id = ResourceLocation.tryParse(rawId);
        if (id == null || !BuiltInRegistries.BLOCK.containsKey(id)) {
            return null;
        }
        return BuiltInRegistries.BLOCK.get(id);*/
        //?}
    }

    public static TextureAtlasSprite findSprite(TextureAtlas atlas, String rawSpriteId) {
        if (atlas == null || rawSpriteId == null) {
            return null;
        }
        TextureAtlasAccessor accessor = (TextureAtlasAccessor) atlas;
        //? if >=1.21.11 {
        Identifier id = Identifier.tryParse(rawSpriteId);
        return id == null ? null : accessor.vibrantblocks$getTexturesByName().get(id);
        //?} else {
        /*ResourceLocation id = ResourceLocation.tryParse(rawSpriteId);
        return id == null ? null : accessor.vibrantblocks$getTexturesByName().get(id);*/
        //?}
    }

    public static String spriteId(SpriteContents contents) {
        return contents.name().toString();
    }

    public static boolean isImageClosed(NativeImage image) {
        if (image == null) {
            return true;
        }
        //? if >=26.1 {
        return image.isClosed();
        //?} else {
        /*return false;*/
        //?}
    }

    public static net.minecraft.client.gui.screens.Screen currentScreen(Minecraft mc) {
        if (mc == null) {
            return null;
        }
        //? if >=26.2 {
        return mc.gui != null ? mc.gui.screen() : null;
        //?} else {
        /*return mc.screen;*/
        //?}
    }

    public static void setScreen(Minecraft mc, net.minecraft.client.gui.screens.Screen screen) {
        if (mc == null) {
            return;
        }
        //? if >=26.2 {
        if (mc.gui != null) {
            mc.gui.setScreen(screen);
        }
        //?} else {
        /*mc.setScreen(screen);*/
        //?}
    }

    public static void rebuildWorldChunks(Minecraft mc) {
        if (mc == null || mc.level == null || mc.levelRenderer == null) {
            return;
        }
        //? if >=26.2 {
        if (mc.options != null && mc.gameRenderer != null && mc.gameRenderer.mainCamera() != null) {
            mc.levelRenderer.invalidateCompiledGeometry(
                    mc.level, mc.options, mc.gameRenderer.mainCamera(), mc.getBlockColors());
        }
        //?} else {
        /*mc.levelRenderer.allChanged();*/
        //?}
    }

    public static int readPixelArgb(NativeImage image, int x, int y) {
        //? if >=1.21.2 {
        return image.getPixel(x, y);
        //?} else {
        /*return ColorTransform.abgrToArgb(image.getPixelRGBA(x, y));*/
        //?}
    }

    public static void writePixelArgb(NativeImage image, int x, int y, int argb) {
        //? if >=1.21.2 {
        image.setPixel(x, y, argb);
        //?} else {
        /*image.setPixelRGBA(x, y, ColorTransform.argbToAbgr(argb));*/
        //?}
    }

    public static void uploadStaticSpriteLegacy(TextureAtlas atlas, TextureAtlasSprite sprite) {
        //? if >=1.21.5 && <1.21.11 {
        /*sprite.uploadFirstFrame(atlas.getTexture());*/
        //?} elif <1.21.5 {
        /*atlas.bind();
        sprite.uploadFirstFrame();*/
        //?}
    }

    public static DiscoveryResult discoverBlocks(Minecraft mc) {
        Set<String> tinted = new HashSet<>();
        Map<String, Set<String>> untintedSprites = new LinkedHashMap<>();

        BlockColors colors = mc.getBlockColors();
        BlockColorsAccess access = (BlockColorsAccess) colors;
        RandomSource random = RandomSource.create(42L);

        //? if >=26.1 {
        BlockStateModelSet blockModels = mc.getModelManager().getBlockStateModelSet();
        FluidStateModelSet fluidModels = mc.getModelManager().getFluidStateModelSet();
        List<BlockStateModelPart> parts = new ArrayList<>();
        //?} elif >=1.21.5 {
        /*BlockModelShaper shaper = mc.getBlockRenderer().getBlockModelShaper();
        List<BlockModelPart> parts = new ArrayList<>();*/
        //?} else {
        /*BlockModelShaper shaper = mc.getBlockRenderer().getBlockModelShaper();*/
        //?}

        for (Block block : BuiltInRegistries.BLOCK) {
            String id = blockId(block);
            if (id == null || "minecraft:air".equals(id) || "minecraft:void_air".equals(id) || "minecraft:cave_air".equals(id)) {
                continue;
            }
            if ("minecraft:water".equals(id) || access.vibrantblocks$hasTint(block)) {
                tinted.add(id);
                continue;
            }

            Set<String> foundSprites = new LinkedHashSet<>();
            BlockState defaultState = block.defaultBlockState();
            FluidState fluidState = defaultState.getFluidState();

            if (!fluidState.isEmpty()) {
                //? if >=26.1 {
                FluidModel fm = fluidModels.get(fluidState);
                if (fm != null) {
                    if (fm.tintSource() != null) {
                        tinted.add(id);
                        continue;
                    }
                    addMaterialSprite(foundSprites, fm.stillMaterial());
                    addMaterialSprite(foundSprites, fm.flowingMaterial());
                    addMaterialSprite(foundSprites, fm.overlayMaterial());
                }
                //?} else {
                /*if ("minecraft:lava".equals(id)) {
                    foundSprites.add("minecraft:block/lava_still");
                    foundSprites.add("minecraft:block/lava_flow");
                }*/
                //?}
            }

            List<BlockState> statesToSample = sampleStates(block, defaultState);
            for (BlockState state : statesToSample) {
                //? if >=26.1 {
                BlockStateModel model = blockModels.get(state);
                if (model == null || model == blockModels.missingModel()) {
                    continue;
                }
                parts.clear();
                model.collectParts(random, parts);
                for (BlockStateModelPart part : parts) {
                    for (Direction dir : QUERY_DIRECTIONS) {
                        List<BakedQuad> quads = part.getQuads(dir);
                        if (quads == null) {
                            continue;
                        }
                        for (BakedQuad quad : quads) {
                            BakedQuad.MaterialInfo info = quad.materialInfo();
                            if (info != null && !info.isTinted() && info.sprite() != null) {
                                addSprite(foundSprites, info.sprite());
                            }
                        }
                    }
                }
                //?} elif >=1.21.5 {
                /*BlockStateModel model = shaper.getBlockModel(state);
                if (model == null) {
                    continue;
                }
                parts.clear();
                model.collectParts(random, parts);
                for (BlockModelPart part : parts) {
                    for (Direction dir : QUERY_DIRECTIONS) {
                        List<BakedQuad> quads = part.getQuads(dir);
                        if (quads == null) {
                            continue;
                        }
                        for (BakedQuad quad : quads) {
                            if (!quad.isTinted() && quad.sprite() != null) {
                                addSprite(foundSprites, quad.sprite());
                            }
                        }
                    }
                }*/
                //?} else {
                /*BakedModel model = shaper.getBlockModel(state);
                if (model == null) {
                    continue;
                }
                for (Direction dir : QUERY_DIRECTIONS) {
                    List<BakedQuad> quads = model.getQuads(state, dir, random);
                    if (quads == null) {
                        continue;
                    }
                    for (BakedQuad quad : quads) {
                        if (!quad.isTinted() && quad.getSprite() != null) {
                            addSprite(foundSprites, quad.getSprite());
                        }
                    }
                }*/
                //?}
            }

            if (!foundSprites.isEmpty()) {
                untintedSprites.put(id, foundSprites);
            }
        }

        return new DiscoveryResult(tinted, untintedSprites);
    }

    private static List<BlockState> sampleStates(Block block, BlockState defaultState) {
        var all = block.getStateDefinition().getPossibleStates();
        if (all.size() <= 1) {
            return List.of(defaultState);
        }
        int count = Math.min(MAX_STATES_PER_BLOCK, all.size());
        List<BlockState> sampled = new ArrayList<>(count);
        sampled.add(defaultState);
        int step = Math.max(1, all.size() / count);
        for (int i = 0; i < all.size() && sampled.size() < count; i += step) {
            BlockState st = all.get(i);
            if (st != defaultState) {
                sampled.add(st);
            }
        }
        return sampled;
    }

    private static void addSprite(Set<String> out, TextureAtlasSprite sprite) {
        if (sprite == null || sprite.contents() == null) {
            return;
        }
        String name = spriteId(sprite.contents());
        if (!name.contains("missingno")) {
            out.add(name);
        }
    }

    //? if >=26.1 {
    private static void addMaterialSprite(
            Set<String> out,
            net.minecraft.client.resources.model.sprite.Material.Baked material) {
        if (material != null && material.sprite() != null) {
            addSprite(out, material.sprite());
        }
    }
    //?}
}
