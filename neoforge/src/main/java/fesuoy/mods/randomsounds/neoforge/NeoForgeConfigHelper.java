package fesuoy.mods.randomsounds.neoforge;

import fesuoy.mods.randomsounds.platform.ConfigHelper;
import net.neoforged.fml.loading.FMLPaths;

import java.nio.file.Path;

public class NeoForgeConfigHelper implements ConfigHelper {
    @Override
    public Path getConfigDir() {
        return FMLPaths.CONFIGDIR.get();
    }
}
