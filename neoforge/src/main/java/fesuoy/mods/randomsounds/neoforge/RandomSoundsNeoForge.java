package fesuoy.mods.randomsounds.neoforge;

import fesuoy.mods.randomsounds.RandomSounds;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(RandomSounds.MOD_ID)
public class RandomSoundsNeoForge {
    public RandomSoundsNeoForge(ModContainer container) {
        NeoForgeConfigRegistration.register(container);
        RandomSounds.init();
    }
}
