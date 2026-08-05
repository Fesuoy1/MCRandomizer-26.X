package fesuoy.mods.randomsounds.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import fesuoy.mods.randomsounds.RandomSounds;
import fesuoy.mods.randomsounds.platform.PlatformHelper;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public class ConfigStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Path configPath;

    public static ModConfig load() {
        resolvePath();
        if (Files.exists(configPath)) {
            try (Reader reader = Files.newBufferedReader(configPath)) {
                ModConfig config = GSON.fromJson(reader, ModConfig.class);
                if (config != null) {
                    config.normalize();
                    return config;
                }
            } catch (IOException e) {
                RandomSounds.LOGGER.error("ConfigStore.load: IO error, using defaults", e);
                return new ModConfig();
            }
        }
        return new ModConfig();
    }

    public static void save(ModConfig config) {
        resolvePath();
        try {
            Files.createDirectories(configPath.getParent());
            try (Writer writer = Files.newBufferedWriter(configPath)) {
                GSON.toJson(config, writer);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to save config", e);
        }
    }

    private static void resolvePath() {
        if (configPath == null) {
            configPath = PlatformHelper.getConfigDir().resolve(RandomSounds.MOD_ID + ".json");
        }
    }
}
