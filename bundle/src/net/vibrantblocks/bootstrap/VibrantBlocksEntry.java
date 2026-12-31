package net.vibrantblocks.bootstrap;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Selects and initializes only the era package matching the running Minecraft version.
 */
public final class VibrantBlocksEntry implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("vibrantblocks");

    static String activeMinecraftVersion() {
        return FabricLoader.getInstance()
                .getModContainer("minecraft")
                .map(c -> c.getMetadata().getVersion().getFriendlyString())
                .orElse(null);
    }

    @Override
    public void onInitializeClient() {
        String mcVersion = activeMinecraftVersion();
        String era = EraSelector.select(mcVersion);
        if (era == null) {
            LOGGER.error("Unsupported Minecraft version for VibrantBlocks: {}", mcVersion);
            return;
        }
        String entryClassName = "net.vibrantblocks." + era + ".VibrantBlocksMod";
        try {
            Class<?> cls = Class.forName(entryClassName);
            Object instance = cls.getDeclaredConstructor().newInstance();
            if (instance instanceof ClientModInitializer initializer) {
                initializer.onInitializeClient();
                LOGGER.info("Loaded VibrantBlocks for Minecraft {} ({})", mcVersion, era);
            }
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException("Failed to initialize " + entryClassName + " for Minecraft " + mcVersion, ex);
        }
    }
}
