package fesuoy.mods.randomsounds.platform;

import java.nio.file.Path;
import java.util.ServiceLoader;

public class PlatformHelper {
    private static ConfigHelper configHelper;

    public static ConfigHelper getConfigHelper() {
        if (configHelper == null) {
            configHelper = ServiceLoader.load(ConfigHelper.class)
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Failed to load ConfigHelper"));
        }
        return configHelper;
    }

    public static Path getConfigDir() {
        return getConfigHelper().getConfigDir();
    }
}
