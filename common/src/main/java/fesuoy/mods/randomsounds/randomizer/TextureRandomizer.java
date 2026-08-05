package fesuoy.mods.randomsounds.randomizer;

import com.mojang.blaze3d.platform.NativeImage;
import fesuoy.mods.randomsounds.config.ShuffleScope;
import fesuoy.mods.randomsounds.mixin.TextureManagerAccessor;
import fesuoy.mods.randomsounds.RandomSounds;
import fesuoy.mods.randomsounds.randomizer.SeedManager.RandomizerType;
import fesuoy.mods.randomsounds.randomizer.TexturePoolHelper.PoolImage;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.ReloadableTexture;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TextureRandomizer {
    private static Map<Identifier, AbstractTexture> textureBackup = null;
    private static List<DynamicTexture> trackedDynamicTextures = new ArrayList<>();

    public static void rebuild(TextureManager textureManager, ResourceManager resourceManager) {
        Map<Identifier, AbstractTexture> byPath = ((TextureManagerAccessor) textureManager).getByPath();
        if (byPath == null || byPath.isEmpty()) return;

        ShuffleScope scope = SeedManager.getShuffleScope(RandomizerType.TEXTURES);

        if (!SeedManager.shouldRandomize(RandomizerType.TEXTURES)) {
            restoreBackedUp(byPath);
            return;
        }

        Map<Identifier, Resource> allTextures = resourceManager.listResources(
            "textures", id -> id.getPath().endsWith(".png"));

        for (Identifier id : allTextures.keySet()) {
            if (byPath.containsKey(id)) continue;
            if (id.getPath().startsWith("textures/atlas/")) continue;
            try {
                textureManager.registerAndLoad(id, new SimpleTexture(id));
            } catch (Exception ignored) {
            }
        }

        textureBackup = new HashMap<>(byPath);

        if (scope == ShuffleScope.EVERYTHING) {
            applyEverythingShuffle(byPath);
        } else {
            shuffleByPath(byPath, scope);
        }
    }

    public static void rehash(TextureManager textureManager) {
        Map<Identifier, AbstractTexture> byPath = ((TextureManagerAccessor) textureManager).getByPath();
        if (byPath == null || byPath.isEmpty()) return;

        ShuffleScope scope = SeedManager.getShuffleScope(RandomizerType.TEXTURES);

        if (!SeedManager.shouldRandomize(RandomizerType.TEXTURES)) {
            restoreBackedUp(byPath);
            return;
        }

        if (textureBackup != null) {
            byPath.putAll(textureBackup);
        }

        textureBackup = new HashMap<>(byPath);

        if (scope == ShuffleScope.EVERYTHING) {
            applyEverythingShuffle(byPath);
        } else {
            shuffleByPath(byPath, scope);
        }
    }

    private static void restoreBackedUp(Map<Identifier, AbstractTexture> byPath) {
        if (textureBackup != null) {
            byPath.putAll(textureBackup);
            textureBackup = null;
        }
        closeTrackedTextures();
    }

    private static void closeTrackedTextures() {
        for (DynamicTexture dt : trackedDynamicTextures) {
            try { dt.close(); } catch (Exception ignored) {}
        }
        trackedDynamicTextures.clear();
    }

    private static void applyEverythingShuffle(Map<Identifier, AbstractTexture> byPath) {
        List<PoolImage> pool = new ArrayList<>();
        for (PoolImage pi : TexturePoolHelper.everythingPool()) {
            if (!pi.animated()) pool.add(pi);
        }
        if (pool.isEmpty()) return;

        closeTrackedTextures();

        Identifier missingLocation = MissingTextureAtlasSprite.getLocation();
        Map<Identifier, AbstractTexture> newByPath = new HashMap<>();

        for (var entry : byPath.entrySet()) {
            AbstractTexture tex = entry.getValue();
            if (tex instanceof TextureAtlas) {
                newByPath.put(entry.getKey(), tex);
                continue;
            }
            if (entry.getKey().equals(missingLocation)) {
                newByPath.put(entry.getKey(), tex);
                continue;
            }
            if (!(tex instanceof ReloadableTexture)) {
                newByPath.put(entry.getKey(), tex);
                continue;
            }

            RandomSource random = SeedManager.getForked(
                Identifier.fromNamespaceAndPath(RandomSounds.MOD_ID, "texture_everything_" + entry.getKey().toString().replace(':', '_').replace('/', '_')),
                RandomizerType.TEXTURES);
            PoolImage source = pool.get(random.nextInt(pool.size()));
            NativeImage copy = TexturePoolHelper.deepCopy(source.image());
            DynamicTexture dynTex = new DynamicTexture(() -> entry.getKey().toString(), copy);
            trackedDynamicTextures.add(dynTex);
            newByPath.put(entry.getKey(), dynTex);
        }

        byPath.clear();
        byPath.putAll(newByPath);
    }

    private static void shuffleByPath(Map<Identifier, AbstractTexture> byPath, ShuffleScope scope) {
        Map<String, List<Identifier>> categories = new HashMap<>();
        for (var entry : byPath.entrySet()) {
            AbstractTexture tex = entry.getValue();
            if (tex instanceof TextureAtlas) continue;
            if (!(tex instanceof ReloadableTexture)) continue;
            Identifier id = entry.getKey();
            categories.computeIfAbsent(groupKey(id, scope), k -> new ArrayList<>()).add(id);
        }

        Map<Identifier, Identifier> shuffleMapping = new HashMap<>();
        for (var categoryEntries : categories.entrySet()) {
            var keys = categoryEntries.getValue();
            if (keys.size() < 2) continue;

            var shuffledKeys = new ArrayList<>(keys);
            RandomSource random = SeedManager.getForked(
                Identifier.fromNamespaceAndPath(RandomSounds.MOD_ID, "texture_" + categoryEntries.getKey()), RandomizerType.TEXTURES);
            for (int i = shuffledKeys.size() - 1; i > 0; i--) {
                int j = random.nextInt(i + 1);
                var temp = shuffledKeys.get(i);
                shuffledKeys.set(i, shuffledKeys.get(j));
                shuffledKeys.set(j, temp);
            }

            for (int i = 0; i < keys.size(); i++) {
                shuffleMapping.put(keys.get(i), shuffledKeys.get(i));
            }
        }

        Map<Identifier, AbstractTexture> newByPath = new HashMap<>();
        for (var entry : byPath.entrySet()) {
            Identifier shuffled = shuffleMapping.get(entry.getKey());
            Identifier targetKey = shuffled != null ? shuffled : entry.getKey();
            newByPath.put(targetKey, entry.getValue());
        }

        byPath.clear();
        byPath.putAll(newByPath);
    }

    private static String groupKey(Identifier id, ShuffleScope scope) {
        return switch (scope) {
            case PER_NAMESPACE -> id.getNamespace();
            case PER_CATEGORY -> {
                String path = id.getPath();
                if (path.startsWith("textures/")) {
                    path = path.substring("textures/".length());
                }
                yield path.contains("/") ? path.substring(0, path.indexOf('/')) : "other";
            }
            default -> "global";
        };
    }
}
