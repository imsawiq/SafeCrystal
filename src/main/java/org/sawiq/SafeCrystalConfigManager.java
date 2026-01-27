package org.sawiq;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class SafeCrystalConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "safecrystal.json";

    private static SafeCrystalConfig config = new SafeCrystalConfig();

    private SafeCrystalConfigManager() {
    }

    public static SafeCrystalConfig get() {
        return config;
    }

    public static void load() {
        Path path = getConfigPath();
        if (!Files.exists(path)) {
            save();
            return;
        }

        try {
            String json = Files.readString(path, StandardCharsets.UTF_8);
            SafeCrystalConfig loaded = GSON.fromJson(json, SafeCrystalConfig.class);
            if (loaded != null) {
                config = loaded;
            }
        } catch (Exception ignored) {
            config = new SafeCrystalConfig();
        }

        config.rebuildCache();
    }

    public static void save() {
        Path path = getConfigPath();
        try {
            Files.createDirectories(path.getParent());
            String json = GSON.toJson(config);
            Files.writeString(path, json, StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
        config.rebuildCache();
    }

    private static Path getConfigPath() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }
}
