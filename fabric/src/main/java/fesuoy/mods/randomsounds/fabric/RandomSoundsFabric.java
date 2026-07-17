package fesuoy.mods.randomsounds.fabric;

import fesuoy.mods.randomsounds.RandomSounds;
import net.fabricmc.api.ModInitializer;

public class RandomSoundsFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        RandomSounds.init();
    }
}
