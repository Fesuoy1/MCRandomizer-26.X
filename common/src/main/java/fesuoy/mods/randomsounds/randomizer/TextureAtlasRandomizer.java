package fesuoy.mods.randomsounds.randomizer;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import fesuoy.mods.randomsounds.RandomSounds;
import fesuoy.mods.randomsounds.mixin.TextureAtlasAccessor;
import fesuoy.mods.randomsounds.mixin.TextureManagerAccessor;
import fesuoy.mods.randomsounds.randomizer.SeedManager.RandomizerType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TextureAtlasRandomizer {
    private static Map<Identifier, Map<Identifier, TextureAtlasSprite>> originalRegions = new LinkedHashMap<>();
    private static Map<Identifier, NativeImage[]> originalPixelData = new HashMap<>();
    private static Field byMipLevelField;
    private static Field textureField;
    private static Field paddingField;

    static {
        try {
            // TODO: use accessors instead of reflections
            byMipLevelField = SpriteContents.class.getDeclaredField("byMipLevel");
            byMipLevelField.setAccessible(true);
            textureField = AbstractTexture.class.getDeclaredField("texture");
            textureField.setAccessible(true);
            paddingField = TextureAtlasSprite.class.getDeclaredField("padding");
            paddingField.setAccessible(true);
        } catch (Exception e) {
            RandomSounds.LOGGER.error("Failed to access texture reflection fields", e);
        }
    }

    public static void saveOriginal(Map<Identifier, TextureAtlasSprite> regions, Identifier atlasLocation) {
        originalRegions.put(atlasLocation, new LinkedHashMap<>(regions));
        for (var sprite : regions.values()) {
            if (sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation())) continue;
            NativeImage[] mipData = getByMipLevel(sprite);
            if (mipData != null) {
                originalPixelData.put(sprite.contents().name(), mipData.clone());
            }
        }
    }

    public static void shuffleRegions(Map<Identifier, TextureAtlasSprite> regions, Identifier atlasLocation) {
        if (!SeedManager.shouldRandomize(RandomizerType.ATLAS)) return;
        if (!SeedManager.isAtlasInScope(atlasLocation)) return;
        if (regions == null || regions.size() < 2) return;

        Identifier missingLocation = MissingTextureAtlasSprite.getLocation();
        var entries = new ArrayList<>(regions.entrySet());
        entries.removeIf(e -> e.getKey().equals(missingLocation));
        if (entries.size() < 2) return;

        int n = entries.size();
        var sprites = new ArrayList<TextureAtlasSprite>(n);
        var widths = new int[n];
        var heights = new int[n];
        for (int i = 0; i < n; i++) {
            TextureAtlasSprite sprite = entries.get(i).getValue();
            sprites.add(sprite);
            widths[i] = sprite.contents().width();
            heights[i] = sprite.contents().height();
        }

        NativeImage[][] current = new NativeImage[n][];
        for (int i = 0; i < n; i++) {
            current[i] = getByMipLevel(sprites.get(i));
            if (current[i] == null) return;
        }

        var groups = new LinkedHashMap<String, List<Integer>>();
        for (int i = 0; i < n; i++) {
            groups.computeIfAbsent(widths[i] + "x" + heights[i], k -> new ArrayList<>()).add(i);
        }

        RandomSource random = SeedManager.getForked(
            Identifier.fromNamespaceAndPath(RandomSounds.MOD_ID, "atlas_" + atlasLocation.getPath().replace('/', '_')),
            RandomizerType.ATLAS);

        for (var group : groups.entrySet()) {
            var indices = group.getValue();
            if (indices.size() < 2) continue;
            int[] perm = new int[indices.size()];
            for (int i = 0; i < perm.length; i++) perm[i] = i;
            for (int i = perm.length - 1; i > 0; i--) {
                int j = random.nextInt(i + 1);
                int t = perm[i]; perm[i] = perm[j]; perm[j] = t;
            }
            var temp = new NativeImage[indices.size()][];
            for (int i = 0; i < indices.size(); i++) {
                temp[i] = current[indices.get(i)];
            }
            for (int i = 0; i < indices.size(); i++) {
                current[indices.get(i)] = temp[perm[i]];
            }
        }

        for (int i = 0; i < n; i++) {
            setByMipLevel(sprites.get(i), current[i]);
        }
    }

    public static void rehash() {
        if (byMipLevelField == null || textureField == null) return;
        if (originalRegions.isEmpty()) return;

        var mc = Minecraft.getInstance();
        var byPath = ((TextureManagerAccessor) mc.getTextureManager()).getByPath();

        for (var entry : byPath.entrySet()) {
            if (!(entry.getValue() instanceof TextureAtlas atlas)) continue;
            Identifier atlasLocation = entry.getKey();

            var texturesByName = getTexturesByName(atlas);
            if (texturesByName == null || texturesByName.size() < 2) continue;

            var sprites = new ArrayList<>(texturesByName.values().stream()
                .filter(s -> !s.contents().name().equals(MissingTextureAtlasSprite.getLocation()))
                .toList());
            if (sprites.size() < 2) continue;

            if (SeedManager.shouldRandomize(RandomizerType.ATLAS) && SeedManager.isAtlasInScope(atlasLocation)) {
                applyShuffle(atlas, atlasLocation, sprites);
            } else {
                forceRestore(atlas, atlasLocation);
            }
        }
    }

    private static void applyShuffle(TextureAtlas atlas, Identifier atlasLocation, List<TextureAtlasSprite> sprites) {
        for (var sprite : sprites) {
            NativeImage[] original = originalPixelData.get(sprite.contents().name());
            if (original != null) {
                setByMipLevel(sprite, original);
            }
        }

        boolean sameSizeOnly = SeedManager.isAtlasShuffleSameSizeOnly();
        if (!sameSizeOnly) {
            int n = sprites.size();
            NativeImage[][] current = new NativeImage[n][];
            int[] widths = new int[n];
            int[] heights = new int[n];
            for (int i = 0; i < n; i++) {
                TextureAtlasSprite sprite = sprites.get(i);
                current[i] = getByMipLevel(sprite);
                if (current[i] == null) return;
                widths[i] = sprite.contents().width();
                heights[i] = sprite.contents().height();
            }

            Map<String, List<Integer>> groups = new LinkedHashMap<>();
            for (int i = 0; i < n; i++) {
                groups.computeIfAbsent(widths[i] + "x" + heights[i], k -> new ArrayList<>()).add(i);
            }

            RandomSource random = SeedManager.getForked(
                Identifier.fromNamespaceAndPath(RandomSounds.MOD_ID, "atlas_rehash_" + atlasLocation.getPath().replace('/', '_')),
                RandomizerType.ATLAS);

            for (var group : groups.entrySet()) {
                var indices = group.getValue();
                if (indices.size() < 2) continue;
                int[] perm = new int[indices.size()];
                for (int i = 0; i < perm.length; i++) perm[i] = i;
                for (int i = perm.length - 1; i > 0; i--) {
                    int j = random.nextInt(i + 1);
                    int t = perm[i]; perm[i] = perm[j]; perm[j] = t;
                }
                NativeImage[][] temp = new NativeImage[indices.size()][];
                for (int i = 0; i < indices.size(); i++) {
                    temp[i] = current[indices.get(i)];
                }
                for (int i = 0; i < indices.size(); i++) {
                    current[indices.get(i)] = temp[perm[i]];
                }
            }

            for (int i = 0; i < n; i++) {
                setByMipLevel(sprites.get(i), current[i]);
            }

            recreateAndUploadGpuTexture(atlas);
            return;
        }

        int n = sprites.size();
        NativeImage[][] current = new NativeImage[n][];
        int[] widths = new int[n];
        int[] heights = new int[n];
        for (int i = 0; i < n; i++) {
            TextureAtlasSprite sprite = sprites.get(i);
            current[i] = getByMipLevel(sprite);
            if (current[i] == null) return;
            widths[i] = sprite.contents().width();
            heights[i] = sprite.contents().height();
        }

        Map<String, List<Integer>> groups = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            groups.computeIfAbsent(widths[i] + "x" + heights[i], k -> new ArrayList<>()).add(i);
        }

        RandomSource random = SeedManager.getForked(
            Identifier.fromNamespaceAndPath(RandomSounds.MOD_ID, "atlas_rehash_" + atlasLocation.getPath().replace('/', '_')),
            RandomizerType.ATLAS);

        for (var group : groups.entrySet()) {
            var indices = group.getValue();
            if (indices.size() < 2) continue;
            int[] perm = new int[indices.size()];
            for (int i = 0; i < perm.length; i++) perm[i] = i;
            for (int i = perm.length - 1; i > 0; i--) {
                int j = random.nextInt(i + 1);
                int t = perm[i]; perm[i] = perm[j]; perm[j] = t;
            }
            NativeImage[][] temp = new NativeImage[indices.size()][];
            for (int i = 0; i < indices.size(); i++) {
                temp[i] = current[indices.get(i)];
            }
            for (int i = 0; i < indices.size(); i++) {
                current[indices.get(i)] = temp[perm[i]];
            }
        }

        for (int i = 0; i < n; i++) {
            setByMipLevel(sprites.get(i), current[i]);
        }

        recreateAndUploadGpuTexture(atlas);
    }

    private static void forceRestore(TextureAtlas atlas, Identifier atlasLocation) {
        Map<Identifier, TextureAtlasSprite> originalMap = originalRegions.get(atlasLocation);
        if (originalMap == null) return;

        setTexturesByName(atlas, originalMap);

        for (var sprite : originalMap.values()) {
            if (sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation())) continue;
            NativeImage[] original = originalPixelData.get(sprite.contents().name());
            if (original != null) setByMipLevel(sprite, original);
        }

        ((TextureAtlasAccessor) atlas).setSprites(new ArrayList<>(originalMap.values()));
        ((TextureAtlasAccessor) atlas).setAnimatedTexturesStates(new ArrayList<>());
        ((TextureAtlasAccessor) atlas).setSpriteUbos(null);
        ((TextureAtlasAccessor) atlas).setMissingSprite(originalMap.get(MissingTextureAtlasSprite.getLocation()));

        recreateAndUploadGpuTexture(atlas);
    }
        private static void recreateAndUploadGpuTexture(TextureAtlas atlas) {
        Identifier atlasLocation = ((TextureAtlasAccessor) atlas).getLocation();
        int maxMip = getMaxMipLevel(atlas);
        int width = ((TextureAtlasAccessor) atlas).getWidth();
        int height = ((TextureAtlasAccessor) atlas).getHeight();
        if (width <= 0 || height <= 0) return;

        GpuDevice device = RenderSystem.getDevice();
        GpuTexture newTexture;
        try {
            newTexture = device.createTexture(
                atlasLocation::toString,
                15,
                GpuFormat.RGBA8_UNORM,
                width, height, 1, maxMip + 1
            );
        } catch (Exception e) {
            return;
        }

        GpuTextureView newTextureView = device.createTextureView(newTexture);
        GpuTextureView[] newMipViews = new GpuTextureView[maxMip + 1];
        for (int level = 0; level <= maxMip; level++) {
            newMipViews[level] = device.createTextureView(newTexture, level, 1);
        }

        GpuTexture oldTexture = getTexture(atlas);

        try {
            // TODO: use accessors instead of reflections
            textureField.set(atlas, newTexture);
            var textureViewField = AbstractTexture.class.getDeclaredField("textureView");
            textureViewField.setAccessible(true);
            textureViewField.set(atlas, newTextureView);

            ((TextureAtlasAccessor) atlas).setMipViews(newMipViews);
        } catch (Exception e) {
            try { newTexture.close(); } catch (Exception ignored) {}
            try { newTextureView.close(); } catch (Exception ignored) {}
            for (GpuTextureView v : newMipViews) if (v != null) v.close();
            return;
        }

        if (oldTexture != null) oldTexture.close();
        // Don't close oldTextureView/oldMipViews; leak them, GC will clean them up
        try {
            // TODO: use accessors instead of reflections
            var uploadInitialContentsMethod = TextureAtlas.class.getDeclaredMethod("uploadInitialContents");
            uploadInitialContentsMethod.setAccessible(true);
            uploadInitialContentsMethod.invoke(atlas);
        } catch (Exception e) {
            var atlasSprites = ((TextureAtlasAccessor) atlas).getSprites();
            uploadToGpu(atlas, atlasSprites);
        }
    }

    private static void uploadToGpu(TextureAtlas atlas, List<TextureAtlasSprite> sprites) {
        GpuTexture atlasTexture = getTexture(atlas);
        if (atlasTexture == null) return;
        int maxMip = getMaxMipLevel(atlas);

        for (var sprite : sprites) {
            NativeImage[] mipData = getByMipLevel(sprite);
            if (mipData == null) continue;
            int levels = Math.min(maxMip + 1, mipData.length);
            int padding = getPadding(sprite);

            for (int level = 0; level < levels; level++) {
                NativeImage image = mipData[level];
                if (image == null) continue;
                int destX = (sprite.getX() + padding) >> level;
                int destY = (sprite.getY() + padding) >> level;
                int imgW = image.getWidth();
                int imgH = image.getHeight();
                int atlasW = atlasTexture.getWidth(level);
                int atlasH = atlasTexture.getHeight(level);
                if (destX + imgW > atlasW || destY + imgH > atlasH) continue;

                RenderSystem.getDevice()
                    .createCommandEncoder()
                    .writeToTexture(atlasTexture, image, level, 0, destX, destY);
            }
        }
    }

    private static int getPadding(TextureAtlasSprite sprite) {
        try {
            return (int) paddingField.get(sprite);
        } catch (Exception e) {
            return 0;
        }
    }

    public static void resetBackup() {
        originalRegions.clear();
        originalPixelData.clear();
    }

    private static NativeImage[] getByMipLevel(TextureAtlasSprite sprite) {
        try {
            return (NativeImage[]) byMipLevelField.get(sprite.contents());
        } catch (Exception e) {
            RandomSounds.LOGGER.error("Failed to get byMipLevel", e);
            return null;
        }
    }

    private static void setByMipLevel(TextureAtlasSprite sprite, NativeImage[] data) {
        try {
            byMipLevelField.set(sprite.contents(), data);
        } catch (Exception e) {
            RandomSounds.LOGGER.error("Failed to set byMipLevel", e);
        }
    }

    private static GpuTexture getTexture(TextureAtlas atlas) {
        try {
            return (GpuTexture) textureField.get(atlas);
        } catch (Exception e) {
            RandomSounds.LOGGER.error("Failed to get atlas texture", e);
            return null;
        }
    }

    private static Map<Identifier, TextureAtlasSprite> getTexturesByName(TextureAtlas atlas) {
        return ((TextureAtlasAccessor) atlas).getTexturesByName();
    }

    private static void setTexturesByName(TextureAtlas atlas, Map<Identifier, TextureAtlasSprite> map) {
        ((TextureAtlasAccessor) atlas).setTexturesByName(new HashMap<>(map));
    }

    private static int getMaxMipLevel(TextureAtlas atlas) {
        return ((TextureAtlasAccessor) atlas).getMaxMipLevel();
    }
}
