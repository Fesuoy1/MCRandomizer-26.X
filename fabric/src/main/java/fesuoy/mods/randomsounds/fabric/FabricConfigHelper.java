package fesuoy.mods.randomsounds.fabric;

import fesuoy.mods.randomsounds.platform.ConfigHelper;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Path;

public class FabricConfigHelper implements ConfigHelper {
    @Override
    public Path getConfigDir() {
        return FabricLoader.getInstance().getConfigDir();
    }
}
