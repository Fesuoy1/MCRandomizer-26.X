package fesuoy.mods.randomsounds;

import com.mojang.logging.LogUtils;
import fesuoy.mods.randomsounds.config.ConfigStore;
import fesuoy.mods.randomsounds.config.ModConfig;
import fesuoy.mods.randomsounds.randomizer.SeedManager;
import org.slf4j.Logger;

public class RandomSounds {
    public static final String MOD_ID = "randomsounds";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static void init() {
        ModConfig cfg = ConfigStore.load();
        SeedManager.init(cfg);
    }
}
