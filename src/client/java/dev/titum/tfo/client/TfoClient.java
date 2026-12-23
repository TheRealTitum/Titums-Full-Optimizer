package dev.titum.tfo.client;

import dev.titum.tfo.TfoMod;
import net.fabricmc.api.ClientModInitializer;

public final class TfoClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        TfoMod.LOGGER.info("TFO client systems initialized.");
    }
}
