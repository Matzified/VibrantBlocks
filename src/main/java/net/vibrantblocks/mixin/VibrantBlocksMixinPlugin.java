package net.vibrantblocks.mixin;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Enables the optional Sodium tint mixin only when Sodium is present.
 */
public final class VibrantBlocksMixinPlugin implements IMixinConfigPlugin {
    private static final String SODIUM_MIXIN = "net.vibrantblocks.mixin.SodiumColorProviderRegistryMixin";
    private static final String SODIUM_REGISTRY_RESOURCE =
            "net/caffeinemc/mods/sodium/client/model/color/ColorProviderRegistry.class";

    private boolean sodiumPresent;

    @Override
    public void onLoad(String mixinPackage) {
        ClassLoader cl = VibrantBlocksMixinPlugin.class.getClassLoader();
        sodiumPresent = cl != null && cl.getResource(SODIUM_REGISTRY_RESOURCE) != null;
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (SODIUM_MIXIN.equals(mixinClassName)) {
            return sodiumPresent;
        }
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
