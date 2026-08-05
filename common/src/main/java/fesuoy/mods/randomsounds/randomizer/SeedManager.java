package fesuoy.mods.randomsounds.randomizer;

import fesuoy.mods.randomsounds.config.AtlasScope;
import fesuoy.mods.randomsounds.config.ModConfig;
import fesuoy.mods.randomsounds.config.ShuffleScope;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.level.levelgen.RandomSupport;

public class SeedManager {
    private static ModConfig config;
    private static long effectiveSoundSeed;
    private static long effectiveTextureSeed;
    private static long effectiveModelSeed;
    private static long effectiveTranslationSeed;

    private static long cachedSoundSeed;
    private static long cachedTextureSeed;
    private static long cachedModelSeed;
    private static long cachedTranslationSeed;
    private static PositionalRandomFactory soundPositional;
    private static PositionalRandomFactory texturePositional;
    private static PositionalRandomFactory modelPositional;
    private static PositionalRandomFactory translationPositional;

    public static void init(ModConfig cfg) {
        config = cfg;
        cfg.normalize();
        boolean soundOn = cfg.soundEnabled;
        boolean textureOn = cfg.textureEnabled;
        boolean blockModelOn = cfg.blockModelEnabled;
        boolean itemModelOn = cfg.itemModelEnabled;
        boolean translationOn = cfg.translationEnabled;
        boolean atlasOn = cfg.atlasEnabled;

        effectiveSoundSeed = cfg.soundSeed == 0 && soundOn
            ? RandomSupport.generateUniqueSeed()
            : cfg.soundSeed;
        effectiveTextureSeed = cfg.textureSeed == 0 && (atlasOn || textureOn)
            ? RandomSupport.generateUniqueSeed()
            : cfg.textureSeed;
        effectiveModelSeed = cfg.modelSeed == 0 && (blockModelOn || itemModelOn)
            ? RandomSupport.generateUniqueSeed()
            : cfg.modelSeed;
        effectiveTranslationSeed = cfg.translationSeed == 0 && translationOn
            ? RandomSupport.generateUniqueSeed()
            : cfg.translationSeed;

        soundPositional = null;
        texturePositional = null;
        modelPositional = null;
        translationPositional = null;
    }

    public static boolean shouldRandomize(RandomizerType type) {
        if (config == null) return false;
        return switch (type) {
            case SOUNDS -> config.soundEnabled;
            case ATLAS -> config.atlasEnabled;
            case TEXTURES -> config.textureEnabled;
            case BLOCK_MODELS -> config.blockModelEnabled;
            case ITEM_MODELS -> config.itemModelEnabled;
            case TRANSLATIONS -> config.translationEnabled;
        };
    }

    public static ShuffleScope getShuffleScope(RandomizerType type) {
        if (config == null) return ShuffleScope.OFF;
        return switch (type) {
            case SOUNDS -> config.soundScope;
            case TEXTURES -> config.textureScope;
            case BLOCK_MODELS -> config.blockModelScope;
            case ITEM_MODELS -> config.itemModelScope;
            case ATLAS -> ShuffleScope.OFF;
            case TRANSLATIONS -> config.translationScope;
        };
    }

    public static boolean isAtlasInScope(Identifier atlasLocation) {
        if (config == null || !config.atlasEnabled) return false;
        if (config.atlasScope == AtlasScope.ALL || config.atlasScope == AtlasScope.EVERYTHING) return true;
        String path = atlasLocation.getPath();
        return switch (config.atlasScope) {
            case BLOCKS -> path.equals("textures/atlas/blocks.png");
            case ITEMS -> path.equals("textures/atlas/items.png");
            case PARTICLES -> path.equals("textures/atlas/particles.png");
            default -> false;
        };
    }

    public static boolean isAtlasEverything() {
        return config != null && config.atlasScope == AtlasScope.EVERYTHING;
    }

    public static boolean isTextureEverything() {
        return config != null && config.textureScope == ShuffleScope.EVERYTHING;
    }

    public static boolean isAtlasShuffleSameSizeOnly() {
        if (config == null) return true;
        return config.atlasShuffleSameSizeOnly;
    }

    public static boolean isSoundShuffleAcrossTypes() {
        if (config == null) return true;
        return config.soundShuffleAcrossTypes;
    }

    public static long getSeed(RandomizerType type) {
        return switch (type) {
            case SOUNDS -> effectiveSoundSeed;
            case ATLAS, TEXTURES -> effectiveTextureSeed;
            case BLOCK_MODELS, ITEM_MODELS -> effectiveModelSeed;
            case TRANSLATIONS -> effectiveTranslationSeed;
        };
    }

    public static RandomSource getForked(Identifier salt, RandomizerType type) {
        var positional = getPositional(type);
        return positional.fromHashOf(salt);
    }

    private static PositionalRandomFactory getPositional(RandomizerType type) {
        long seed = getSeed(type);
        return switch (type) {
            case SOUNDS -> {
                if (soundPositional == null || cachedSoundSeed != seed) {
                    soundPositional = RandomSource.create(seed).forkPositional();
                    cachedSoundSeed = seed;
                }
                yield soundPositional;
            }
            case ATLAS, TEXTURES -> {
                if (texturePositional == null || cachedTextureSeed != seed) {
                    texturePositional = RandomSource.create(seed).forkPositional();
                    cachedTextureSeed = seed;
                }
                yield texturePositional;
            }
            case BLOCK_MODELS, ITEM_MODELS -> {
                if (modelPositional == null || cachedModelSeed != seed) {
                    modelPositional = RandomSource.create(seed).forkPositional();
                    cachedModelSeed = seed;
                }
                yield modelPositional;
            }
            case TRANSLATIONS -> {
                if (translationPositional == null || cachedTranslationSeed != seed) {
                    translationPositional = RandomSource.create(seed).forkPositional();
                    cachedTranslationSeed = seed;
                }
                yield translationPositional;
            }
        };
    }

    public enum RandomizerType {
        SOUNDS,
        ATLAS,
        TEXTURES,
        BLOCK_MODELS,
        ITEM_MODELS,
        TRANSLATIONS
    }
}