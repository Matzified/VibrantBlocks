package net.vibrantblocks.bootstrap;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Loads only the mixins compiled for the running Minecraft version (plus Sodium hook if present).
 */
public final class VibrantBlocksBundleMixinPlugin implements IMixinConfigPlugin {
    private static final String SODIUM_REGISTRY_RESOURCE =
            "net/caffeinemc/mods/sodium/client/model/color/ColorProviderRegistry.class";

    private String activeEra;
    private boolean sodiumPresent;
    private boolean clientEnv;

    @Override
    public void onLoad(String mixinPackage) {
        clientEnv = FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
        String mcVersion = FabricLoader.getInstance()
                .getModContainer("minecraft")
                .map(c -> c.getMetadata().getVersion().getFriendlyString())
                .orElse(null);
        activeEra = EraSelector.select(mcVersion);
        ClassLoader cl = VibrantBlocksBundleMixinPlugin.class.getClassLoader();
        sodiumPresent = cl != null && cl.getResource(SODIUM_REGISTRY_RESOURCE) != null;
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (!clientEnv || activeEra == null) {
            return false;
        }
        String prefix = "net.vibrantblocks." + activeEra + ".mixin.";
        if (!mixinClassName.startsWith(prefix)) {
            return false;
        }
        if (mixinClassName.endsWith(".SodiumColorProviderRegistryMixin")) {
            return sodiumPresent;
        }
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        if (!clientEnv || activeEra == null) {
            return List.of();
        }
        String base = activeEra + ".mixin.";
        List<String> list = new ArrayList<>(6);
        list.add(base + "BiomeColorsMixin");
        list.add(base + "BlockColorsMixin");
        list.add(base + "SpriteContentsAccessor");
        list.add(base + "TextureAtlasAccessor");
        list.add(base + "TextureAtlasMixin");
        if (sodiumPresent) {
            list.add(base + "SodiumColorProviderRegistryMixin");
        }
        return list;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
