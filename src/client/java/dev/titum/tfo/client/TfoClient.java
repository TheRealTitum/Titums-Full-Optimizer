package dev.titum.tfo.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.titum.tfo.TfoMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.sdl.SDLScancode;

public final class TfoClient implements ClientModInitializer {
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(TfoMod.id("main"));

    private static KeyMapping openConfigKey;

    @Override
    public void onInitializeClient() {
        TfoConfig.load();

        openConfigKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.tfo.open_config",
                InputConstants.Type.KEYBOARD,
                SDLScancode.SDL_SCANCODE_RSHIFT,
                CATEGORY
        ));

        ClientTickEvents.START_CLIENT_TICK.register(client -> TfoDiagnostics.beginTick());
        ClientTickEvents.END_CLIENT_TICK.register(TfoClient::onEndTick);
        ServerTickEvents.START_SERVER_TICK.register(server -> TfoDiagnostics.beginServerTick());
        ServerTickEvents.END_SERVER_TICK.register(server -> TfoDiagnostics.endServerTick());
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> TfoConfig.save());

        TfoMod.LOGGER.info("TFO client systems initialized. Press Right Shift to open settings.");
    }

    private static void onEndTick(Minecraft client) {
        TfoDiagnostics.endTick();

        while (openConfigKey.consumeClick()) {
            if (client.gui.screen() == null) {
                client.gui.setScreen(new TfoConfigScreen());
            }
        }
    }
}
