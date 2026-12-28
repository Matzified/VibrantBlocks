package net.vibrantblocks;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.vibrantblocks.compat.VbCompat;
import net.vibrantblocks.engine.VibrantBlocksController;
import net.vibrantblocks.gui.VibrantBlocksScreen;

/**
 * Standalone Fabric client entrypoint for VibrantBlocks (1.21-26.4).
 */
public final class VibrantBlocksMod implements ClientModInitializer {
    public static final String MOD_ID = "vibrantblocks";
    private static KeyMapping openMenuKey;

    @Override
    public void onInitializeClient() {
        VibrantBlocksController controller = VibrantBlocksController.get();
        controller.init();
        openMenuKey = VbCompat.registerOpenMenuKey();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            controller.tick();
            if (openMenuKey != null) {
                while (openMenuKey.consumeClick()) {
                    if (VbCompat.currentScreen(client) == null) {
                        VbCompat.setScreen(client, new VibrantBlocksScreen(null));
                    }
                }
            }
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> controller.flushAndSave());
    }
}
