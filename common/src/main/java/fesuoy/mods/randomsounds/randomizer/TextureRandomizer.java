package fesuoy.mods.randomsounds.randomizer;

import com.mojang.blaze3d.platform.NativeImage;
import fesuoy.mods.randomsounds.config.ShuffleScope;
import fesuoy.mods.randomsounds.mixin.TextureManagerAccessor;
import fesuoy.mods.randomsounds.mixin.TextureManagerEntryAccessor;
import fesuoy.mods.randomsounds.RandomSounds;
import fesuoy.mods.randomsounds.randomizer.SeedManager.RandomizerType;
import fesuoy.mods.randomsounds.randomizer.TexturePoolHelper.PoolImage;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TextureRandomizer {
    private static Map<Identifier, TextureHandle> handleBackup = null;
    private static final List<TextureResources> trackedGenerated = new ArrayList<>();

    public static void rebuild(TextureManager textureManager, ResourceManager resourceManager) {
        Map<Identifier, Object> byPath = ((TextureManagerAccessor) textureManager).getByPath();
        if (byPath == null || byPath.isEmpty()) return;

        ShuffleScope scope = SeedManager.getShuffleScope(RandomizerType.TEXTURES);

        if (!SeedManager.shouldRandomize(RandomizerType.TEXTURES)) {
            // Vanilla reload already restored the original handles.
            handleBackup = null;
            trackedGenerated.clear();
            return;
        }

        Map<Identifier, net.minecraft.server.packs.resources.Resource> allTextures = resourceManager.listResources(
            "textures", id -> id.getPath().endsWith(".png"));

        for (Identifier id : allTextures.keySet()) {
            if (byPath.containsKey(id)) continue;
            if (id.getPath().startsWith("textures/atlas/")) continue;
            textureManager.registerProvider(id, TextureProvider2d.INSTANCE);
        }

        // Force-load every texture so entry currents are populated before shuffling.
        for (Identifier id : new ArrayList<>(byPath.keySet())) {
            textureManager.getTexture(id);
        }

        // Handles generated before the reload were closed by TextureManager.finishReload.
        trackedGenerated.clear();
        handleBackup = snapshotHandles(byPath);

        if (scope == ShuffleScope.EVERYTHING) {
            applyEverythingShuffle(byPath);
        } else {
            shuffleByPath(byPath, scope);
        }
    }

    public static void rehash(TextureManager textureManager) {
        Map<Identifier, Object> byPath = ((TextureManagerAccessor) textureManager).getByPath();
        if (byPath == null || byPath.isEmpty()) return;

        ShuffleScope scope = SeedManager.getShuffleScope(RandomizerType.TEXTURES);

        if (!SeedManager.shouldRandomize(RandomizerType.TEXTURES)) {
            restoreBackedUp(byPath);
            return;
        }

        for (Identifier id : new ArrayList<>(byPath.keySet())) {
            textureManager.getTexture(id);
        }

        restoreBackedUp(byPath);
        handleBackup = snapshotHandles(byPath);

        if (scope == ShuffleScope.EVERYTHING) {
            applyEverythingShuffle(byPath);
        } else {
            shuffleByPath(byPath, scope);
        }
    }

    private static Map<Identifier, TextureHandle> snapshotHandles(Map<Identifier, Object> byPath) {
        Map<Identifier, TextureHandle> snapshot = new HashMap<>();
        for (var entry : byPath.entrySet()) {
            TextureHandle current = ((TextureManagerEntryAccessor) entry.getValue()).getCurrent();
            if (current != null) {
                snapshot.put(entry.getKey(), current);
            }
        }
        return snapshot;
    }

    private static void restoreBackedUp(Map<Identifier, Object> byPath) {
        if (handleBackup != null) {
            for (var entry : handleBackup.entrySet()) {
                Object managerEntry = byPath.get(entry.getKey());
                if (managerEntry != null) {
                    ((TextureManagerEntryAccessor) managerEntry).setCurrent(entry.getValue());
                }
            }
            handleBackup = null;
        }
        closeTrackedGenerated();
    }

    private static void closeTrackedGenerated() {
        for (TextureResources generated : trackedGenerated) {
            try { generated.close(); } catch (Exception ignored) {}
        }
        trackedGenerated.clear();
    }

    private static boolean isShufflable(Identifier id, Object managerEntry) {
        if (id.equals(MissingTextureAtlasSprite.getLocation())) return false;
        TextureManagerEntryAccessor accessor = (TextureManagerEntryAccessor) managerEntry;
        if (accessor.getCurrent() == null) return false;
        return accessor.getProvider() instanceof TextureProvider2d;
    }

    private static void applyEverythingShuffle(Map<Identifier, Object> byPath) {
        List<PoolImage> pool = new ArrayList<>();
        for (PoolImage pi : TexturePoolHelper.everythingPool()) {
            if (!pi.animated()) pool.add(pi);
        }
        if (pool.isEmpty()) return;

        closeTrackedGenerated();

        for (var entry : byPath.entrySet()) {
            if (!isShufflable(entry.getKey(), entry.getValue())) continue;

            RandomSource random = SeedManager.getForked(
                Identifier.fromNamespaceAndPath(RandomSounds.MOD_ID, "texture_everything_" + entry.getKey().toString().replace(':', '_').replace('/', '_')),
                RandomizerType.TEXTURES);
            PoolImage source = pool.get(random.nextInt(pool.size()));
            NativeImage copy = TexturePoolHelper.deepCopy(source.image());
            TextureResources generated = TextureResources.from2dImage(() -> entry.getKey().toString(), copy);
            trackedGenerated.add(generated);
            ((TextureManagerEntryAccessor) entry.getValue()).setCurrent(generated);
        }
    }

    private static void shuffleByPath(Map<Identifier, Object> byPath, ShuffleScope scope) {
        Map<String, List<Identifier>> categories = new HashMap<>();
        for (var entry : byPath.entrySet()) {
            if (!isShufflable(entry.getKey(), entry.getValue())) continue;
            categories.computeIfAbsent(groupKey(entry.getKey(), scope), k -> new ArrayList<>()).add(entry.getKey());
        }

        Map<Identifier, TextureHandle> handleById = new HashMap<>();
        for (var entry : byPath.entrySet()) {
            handleById.put(entry.getKey(), ((TextureManagerEntryAccessor) entry.getValue()).getCurrent());
        }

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
                Identifier targetId = keys.get(i);
                Identifier sourceId = shuffledKeys.get(i);
                ((TextureManagerEntryAccessor) byPath.get(targetId)).setCurrent(handleById.get(sourceId));
            }
        }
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
