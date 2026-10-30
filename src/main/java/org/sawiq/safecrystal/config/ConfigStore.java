package org.sawiq.safecrystal.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import org.sawiq.safecrystal.SafeCrystalClient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Owns the live {@link SafeCrystalConfig}. Writes go through a temp file so a crash cannot
 * truncate it, and listeners hear about every saved change (the guard rebuilds its item set).
 */
public final class ConfigStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path file;
    private final List<Consumer<SafeCrystalConfig>> listeners = new ArrayList<>();
    private SafeCrystalConfig config = new SafeCrystalConfig();

    public ConfigStore(Path configDir) {
        this.file = configDir.resolve("safecrystal.json");
    }

    public SafeCrystalConfig get() {
        return config;
    }

    public void onChange(Consumer<SafeCrystalConfig> listener) {
        listeners.add(listener);
        listener.accept(config);
    }

    public void load() {
        if (Files.isRegularFile(file)) {
            try {
                SafeCrystalConfig loaded = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), SafeCrystalConfig.class);
                if (loaded != null) {
                    config = loaded;
                }
            } catch (IOException | JsonParseException e) {
                SafeCrystalClient.LOGGER.warn("Could not read {}, using defaults", file, e);
            }
        }
        config.sanitize();
        listeners.forEach(listener -> listener.accept(config));
    }

    public void replace(SafeCrystalConfig updated) {
        config = updated;
        save();
    }

    public void save() {
        config.sanitize();
        try {
            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(temp, GSON.toJson(config), StandardCharsets.UTF_8);
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            SafeCrystalClient.LOGGER.warn("Could not save {}", file, e);
        }
        listeners.forEach(listener -> listener.accept(config));
    }
}
