package fesuoy.mods.randomsounds;

import com.mojang.logging.LogUtils;
import fesuoy.mods.randomsounds.config.ConfigStore;
import fesuoy.mods.randomsounds.config.ModConfig;
import fesuoy.mods.randomsounds.randomizer.BlockModelRandomizer;
import fesuoy.mods.randomsounds.randomizer.ItemModelRandomizer;
import fesuoy.mods.randomsounds.randomizer.SeedManager;
import fesuoy.mods.randomsounds.randomizer.SoundRandomizer;
import fesuoy.mods.randomsounds.randomizer.TextureAtlasRandomizer;
import fesuoy.mods.randomsounds.randomizer.TextureRandomizer;
import fesuoy.mods.randomsounds.randomizer.TranslationRandomizer;
import fesuoy.mods.randomsounds.randomizer.SeedManager.RandomizerType;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;

import java.util.Set;

public class RandomSounds {
    public static final String MOD_ID = "fesuoy_randomizer";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static void init() {
        ModConfig cfg = ConfigStore.load();
        SeedManager.init(cfg);
    }

    public static void applyChanges(Set<RandomizerType> changedDomains) {
        if (changedDomains == null || changedDomains.isEmpty()) return;

        var minecraft = Minecraft.getInstance();

        boolean atlasChanged = changedDomains.contains(RandomizerType.ATLAS);
        boolean soundChanged = changedDomains.contains(RandomizerType.SOUNDS);
        boolean textureChanged = changedDomains.contains(RandomizerType.TEXTURES);
        boolean blockModelChanged = changedDomains.contains(RandomizerType.BLOCK_MODELS);
        boolean itemModelChanged = changedDomains.contains(RandomizerType.ITEM_MODELS);
        boolean translationChanged = changedDomains.contains(RandomizerType.TRANSLATIONS);

        if (atlasChanged) {
            TextureAtlasRandomizer.rehash();
        }
        if (soundChanged) {
            SoundRandomizer.rehash(minecraft.getSoundManager());
        }
        if (textureChanged) {
            TextureRandomizer.rehash(minecraft.getTextureManager());
        }
        if (blockModelChanged) {
            BlockModelRandomizer.rehash();
            if (minecraft.levelExtractor != null) {
                minecraft.levelExtractor.allChanged();
            }
        }
        if (itemModelChanged) {
            ItemModelRandomizer.rehash();
        }
        if (translationChanged) {
            TranslationRandomizer.rehash();
        }
    }
}
