package fesuoy.mods.randomsounds.randomizer;

import fesuoy.mods.randomsounds.RandomSounds;
import fesuoy.mods.randomsounds.randomizer.SeedManager.RandomizerType;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class TextureAtlasRandomizer {
    public static void shuffleRegions(Map<Identifier, TextureAtlasSprite> regions, Identifier atlasLocation) {
        if (!SeedManager.shouldRandomize(RandomizerType.ATLAS)) return;
        if (!SeedManager.isAtlasInScope(atlasLocation)) return;
        if (regions == null || regions.size() < 2) return;

        Identifier missingLocation = MissingTextureAtlasSprite.getLocation();
        var entries = new ArrayList<>(regions.entrySet());
        entries.removeIf(e -> e.getKey().equals(missingLocation));
        if (entries.size() < 2) return;

        var shuffledKeys = new ArrayList<>(entries.stream().map(Map.Entry::getKey).toList());

        RandomSource random = SeedManager.getForked(
            Identifier.fromNamespaceAndPath(RandomSounds.MOD_ID, "atlas_" + atlasLocation.getPath().replace('/', '_')),
            RandomizerType.ATLAS);

        for (int i = shuffledKeys.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            var temp = shuffledKeys.get(i);
            shuffledKeys.set(i, shuffledKeys.get(j));
            shuffledKeys.set(j, temp);
        }

        Map<Identifier, TextureAtlasSprite> shuffledMap = new HashMap<>();
        for (int i = 0; i < entries.size(); i++) {
            shuffledMap.put(shuffledKeys.get(i), entries.get(i).getValue());
        }
        shuffledMap.put(missingLocation, regions.get(missingLocation));

        regions.clear();
        regions.putAll(shuffledMap);
    }
}
