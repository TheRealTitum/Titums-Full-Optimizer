package dev.titum.tfo.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import dev.titum.tfo.TfoMod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class TfoConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("tfo.json");

    private static volatile boolean diagnosticsEnabled;
    private static volatile boolean terrainSectionCacheEnabled = true;

    private TfoConfig() {}

    public static boolean diagnosticsEnabled() {
        return diagnosticsEnabled;
    }

    public static void setDiagnosticsEnabled(boolean enabled) {
        diagnosticsEnabled = enabled;
        save();
    }

    public static boolean terrainSectionCacheEnabled() {
        return terrainSectionCacheEnabled;
    }

    public static void setTerrainSectionCacheEnabled(boolean enabled) {
        terrainSectionCacheEnabled = enabled;
        save();
    }

    public static void load() {
        if (!Files.exists(FILE)) {
            save();
            return;
        }

        try {
            JsonObject root = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            diagnosticsEnabled = root.has("diagnosticsEnabled")
                    && root.get("diagnosticsEnabled").getAsBoolean();
            terrainSectionCacheEnabled = !root.has("terrainSectionCacheEnabled")
                    || root.get("terrainSectionCacheEnabled").getAsBoolean();
        } catch (Exception exception) {
            TfoMod.LOGGER.error("Could not load TFO configuration; using safe defaults.", exception);
            diagnosticsEnabled = false;
            terrainSectionCacheEnabled = true;
        }
    }

    public static void save() {
        JsonObject root = new JsonObject();
        root.addProperty("diagnosticsEnabled", diagnosticsEnabled);
        root.addProperty("terrainSectionCacheEnabled", terrainSectionCacheEnabled);

        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(root));
        } catch (IOException exception) {
            TfoMod.LOGGER.error("Could not save TFO configuration.", exception);
        }
    }
}
