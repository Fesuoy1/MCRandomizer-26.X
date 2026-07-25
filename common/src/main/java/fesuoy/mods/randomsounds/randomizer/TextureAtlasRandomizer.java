package fesuoy.mods.randomsounds.randomizer;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import fesuoy.mods.randomsounds.RandomSounds;
import fesuoy.mods.randomsounds.mixin.AbstractTextureAccessor;
import fesuoy.mods.randomsounds.mixin.GameRendererAccessor;
import fesuoy.mods.randomsounds.mixin.GuiRendererAccessor;
import fesuoy.mods.randomsounds.mixin.SpriteContentsAccessor;
import fesuoy.mods.randomsounds.mixin.TextureAtlasAccessor;
import fesuoy.mods.randomsounds.mixin.TextureAtlasSpriteAccessor;
import fesuoy.mods.randomsounds.mixin.TextureManagerAccessor;
import fesuoy.mods.randomsounds.randomizer.SeedManager.RandomizerType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.GuiItemAtlas;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;

import com.mojang.blaze3d.buffers.GpuBuffer;
import net.minecraft.util.Mth;
import net.minecraft.client.renderer.texture.SpriteContents;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TextureAtlasRandomizer {
    private static Map<Identifier, Map<Identifier, TextureAtlasSprite>> originalRegions = new LinkedHashMap<>();
    private static Map<Identifier, NativeImage[]> originalPixelData = new HashMap<>();

    private static final String SALT_PREFIX = "atlas_";

    public static void saveOriginal(Map<Identifier, TextureAtlasSprite> regions, Identifier atlasLocation) {
        originalRegions.put(atlasLocation, new LinkedHashMap<>(regions));
        for (var sprite : regions.values()) {
            if (sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation())) continue;
            NativeImage[] mipData = getByMipLevel(sprite);
            if (mipData != null) {
                originalPixelData.put(sprite.contents().name(), deepCloneMipData(mipData));
            }
        }
    }

    @SuppressWarnings("resource")
	private static NativeImage[] deepCloneMipData(NativeImage[] source) {
        NativeImage[] result = new NativeImage[source.length];
        for (int i = 0; i < source.length; i++) {
            NativeImage src = source[i];
            if (src == null) {
                result[i] = null;
                continue;
            }
            NativeImage copy = new NativeImage(src.format(), src.getWidth(), src.getHeight(), false);
            ByteBuffer srcBuf = src.getPixelBytes();
            ByteBuffer dstBuf = copy.getPixelBytes();
            int size = Math.min(srcBuf.remaining(), dstBuf.remaining());
            byte[] buf = new byte[size];
            srcBuf.get(0, buf, 0, size);
            dstBuf.put(0, buf, 0, size);
            result[i] = copy;
        }
        return result;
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
        for (var entry : entries) {
            sprites.add(entry.getValue());
        }

        int maxMip = 0;
        NativeImage[][] current = new NativeImage[n][];
        for (int i = 0; i < n; i++) {
            current[i] = getByMipLevel(sprites.get(i));
            if (current[i] != null && current[i].length > maxMip) {
                maxMip = current[i].length;
            }
        }

        RandomSource random = SeedManager.getForked(
            Identifier.fromNamespaceAndPath(RandomSounds.MOD_ID, SALT_PREFIX + atlasLocation.getPath().replace('/', '_')),
            RandomizerType.ATLAS);

        var level0Groups = groupSpritesByDimensions(current, 0, sprites);
        var groupPermutations = generateGroupPermutations(level0Groups, random);

        for (int level = 0; level < maxMip; level++) {
            applyGroupPermutations(current, level, sprites, level0Groups, groupPermutations);
        }
    }

    @SuppressWarnings("deprecation")
	public static void rehash() {
        if (originalRegions.isEmpty()) return;

        var mc = Minecraft.getInstance();
        var byPath = ((TextureManagerAccessor) mc.getTextureManager()).getByPath();
        boolean itemsAtlasModified = false;

        for (var entry : byPath.entrySet()) {
            if (!(entry.getValue() instanceof TextureAtlas atlas)) continue;

            Identifier atlasLocation = ((TextureAtlasAccessor) atlas).getLocation();
            if (atlasLocation == null) continue;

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

            if (atlasLocation.equals(TextureAtlas.LOCATION_ITEMS)) {
                itemsAtlasModified = true;
            }
        }

        if (itemsAtlasModified) {
            invalidateGuiItemAtlas(mc);
        }
    }

    private static void invalidateGuiItemAtlas(Minecraft mc) {
        var gameRenderer = mc.gameRenderer;
        if (gameRenderer == null) return;
        var guiRenderer = ((GameRendererAccessor) gameRenderer).getGuiRenderer();
        if (guiRenderer == null) return;
        GuiItemAtlas oldAtlas = ((GuiRendererAccessor) guiRenderer).getItemAtlas();
        if (oldAtlas != null) {
            try { oldAtlas.close(); } catch (Exception ignored) {}
        }
        ((GuiRendererAccessor) guiRenderer).setItemAtlas(null);
    }

    private static Map<String, List<Integer>> groupSpritesByDimensions(NativeImage[][] current, int level, List<TextureAtlasSprite> sprites) {
        var dims = new String[sprites.size()];
        for (int i = 0; i < sprites.size(); i++) {
            if (current[i] != null && level < current[i].length && current[i][level] != null) {
                dims[i] = current[i][level].getWidth() + "x" + current[i][level].getHeight();
            }
        }
        Map<String, List<Integer>> groups = new LinkedHashMap<>();
        for (int i = 0; i < sprites.size(); i++) {
            if (dims[i] == null) continue;
            groups.computeIfAbsent(dims[i], k -> new ArrayList<>()).add(i);
        }
        return groups;
    }

    private static Map<String, int[]> generateGroupPermutations(Map<String, List<Integer>> level0Groups, RandomSource random) {
        Map<String, int[]> result = new LinkedHashMap<>();
        for (var group : level0Groups.entrySet()) {
            var indices = group.getValue();
            if (indices.size() < 2) continue;
            int m = indices.size();

            int[] perm = new int[m];
            for (int i = 0; i < m; i++) perm[i] = i;
            for (int i = m - 1; i > 0; i--) {
                int j = random.nextInt(i + 1);
                int t = perm[i]; perm[i] = perm[j]; perm[j] = t;
            }

            int[] targetToSource = new int[m];
            for (int t = 0; t < m; t++) {
                targetToSource[t] = perm[t];
            }

            result.put(group.getKey(), targetToSource);
        }
        return result;
    }

    private static void applyGroupPermutations(NativeImage[][] current, int level, List<TextureAtlasSprite> sprites, Map<String, List<Integer>> level0Groups, Map<String, int[]> groupPermutations) {
        var levelImages = new NativeImage[sprites.size()];
        for (int i = 0; i < sprites.size(); i++) {
            if (current[i] != null && level < current[i].length) {
                levelImages[i] = current[i][level];
            }
        }

        for (var group : level0Groups.entrySet()) {
            int[] targetToSource = groupPermutations.get(group.getKey());
            if (targetToSource == null) continue;
            var indices = group.getValue();
            applyPermutation(levelImages, indices, targetToSource);
        }
    }

    private static void applyPermutation(NativeImage[] levelImages, List<Integer> indices, int[] targetToSource) {
        boolean[] visited = new boolean[indices.size()];

        for (int start = 0; start < indices.size(); start++) {
            if (visited[start] || targetToSource[start] == start) continue;

            int globalStart = indices.get(start);
            NativeImage startImage = levelImages[globalStart];
            if (startImage == null) continue;

            byte[] temp = readImageBytes(startImage);

            int prev = start;
            int curr = targetToSource[start];
            visited[prev] = true;

            while (curr != start) {
                int globalCurr = indices.get(curr);
                NativeImage srcImage = levelImages[globalCurr];
                if (srcImage != null && startImage.getWidth() == srcImage.getWidth() && startImage.getHeight() == srcImage.getHeight()) {
                    copyNativeImage(srcImage, levelImages[indices.get(prev)]);
                }
                visited[curr] = true;
                prev = curr;
                curr = targetToSource[curr];
            }

            int globalPrev = indices.get(prev);
            NativeImage finalDest = levelImages[globalPrev];
            if (finalDest != null && startImage.getWidth() == finalDest.getWidth() && startImage.getHeight() == finalDest.getHeight()) {
                writeImageBytes(finalDest, temp);
            }
        }
    }

    private static byte[] readImageBytes(NativeImage img) {
        ByteBuffer buf = img.getPixelBytes();
        byte[] data = new byte[buf.remaining()];
        buf.get(0, data, 0, data.length);
        return data;
    }

    private static void copyNativeImage(NativeImage from, NativeImage to) {
        if (from.getWidth() != to.getWidth() || from.getHeight() != to.getHeight()) return;
        ByteBuffer fromBuf = from.getPixelBytes();
        ByteBuffer toBuf = to.getPixelBytes();
        int size = Math.min(fromBuf.remaining(), toBuf.remaining());
        byte[] temp = new byte[size];
        fromBuf.get(0, temp, 0, size);
        toBuf.put(0, temp, 0, size);
    }

    private static void writeImageBytes(NativeImage img, byte[] data) {
        ByteBuffer buf = img.getPixelBytes();
        buf.put(0, data, 0, Math.min(data.length, buf.remaining()));
    }

    private static void applyShuffle(TextureAtlas atlas, Identifier atlasLocation, List<TextureAtlasSprite> sprites) {
        for (var sprite : sprites) {
            NativeImage[] original = originalPixelData.get(sprite.contents().name());
            if (original != null) {
                setByMipLevel(sprite, deepCloneMipData(original));
            }
        }

        var shuffleable = sprites;
        if (shuffleable.size() < 2) {
            recreateAndUploadGpuTexture(atlas);
            return;
        }

        int n = shuffleable.size();
        int maxMip = 0;
        NativeImage[][] current = new NativeImage[n][];
        for (int i = 0; i < n; i++) {
            current[i] = getByMipLevel(shuffleable.get(i));
            if (current[i] != null && current[i].length > maxMip) {
                maxMip = current[i].length;
            }
        }

        RandomSource random = SeedManager.getForked(
            Identifier.fromNamespaceAndPath(RandomSounds.MOD_ID, SALT_PREFIX + atlasLocation.getPath().replace('/', '_')),
            RandomizerType.ATLAS);

        var level0Groups = groupSpritesByDimensions(current, 0, shuffleable);
        var groupPermutations = generateGroupPermutations(level0Groups, random);

        for (int level = 0; level < maxMip; level++) {
            applyGroupPermutations(current, level, shuffleable, level0Groups, groupPermutations);
        }

        recreateAndUploadGpuTexture(atlas);
    }

    private static void forceRestore(TextureAtlas atlas, Identifier atlasLocation) {
        Map<Identifier, TextureAtlasSprite> originalMap = originalRegions.get(atlasLocation);
        if (originalMap == null) return;

        for (var sprite : originalMap.values()) {
            if (sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation())) continue;
            NativeImage[] original = originalPixelData.get(sprite.contents().name());
            if (original != null) setByMipLevel(sprite, original);
        }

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
        GpuTextureView oldTextureView = ((AbstractTextureAccessor) atlas).getTextureView();
        GpuTextureView[] oldMipViews = ((TextureAtlasAccessor) atlas).getMipViews();

        try {
            ((AbstractTextureAccessor) atlas).setTexture(newTexture);
            ((AbstractTextureAccessor) atlas).setTextureView(newTextureView);
            ((TextureAtlasAccessor) atlas).setMipViews(newMipViews);

            if (oldTexture != null) oldTexture.close();
            if (oldTextureView != null) oldTextureView.close();
            if (oldMipViews != null) {
                for (GpuTextureView v : oldMipViews) if (v != null) v.close();
            }
        } catch (Exception e) {
            try { newTexture.close(); } catch (Exception ignored) {}
            try { newTextureView.close(); } catch (Exception ignored) {}
            for (GpuTextureView v : newMipViews) if (v != null) v.close();
            return;
        }

        var atlasSprites = ((TextureAtlasAccessor) atlas).getSprites();
        uploadToGpu(atlas, atlasSprites);
        reuploadAnimatedSprites(atlas);

        ((TextureAtlasAccessor) atlas).invokeUploadAnimationFrames();
    }

    private static void reuploadAnimatedSprites(TextureAtlas atlas) {
        var atlasAcc = (TextureAtlasAccessor) atlas;
        var sprites = atlasAcc.getSprites();
        var animatedSprites = sprites.stream().filter(TextureAtlasSprite::isAnimated).toList();
        if (animatedSprites.isEmpty()) return;

        var oldStates = atlasAcc.getAnimatedTexturesStates();
        if (oldStates != null) {
            for (var state : oldStates) {
                if (state instanceof AutoCloseable c) {
                    try { c.close(); } catch (Exception ignored) {}
                }
            }
        }
        var oldUbos = atlasAcc.getSpriteUbos();
        if (oldUbos != null) oldUbos.close();

        GpuDevice device = RenderSystem.getDevice();
        int mipLevelCount = atlasAcc.getMipLevelCount();
        int maxMipLevel = atlasAcc.getMaxMipLevel();
        int atlasWidth = atlasAcc.getWidth();
        int atlasHeight = atlasAcc.getHeight();
        Identifier location = atlasAcc.getLocation();

        var validAnimated = animatedSprites.stream().filter(s -> {
            NativeImage[] mipData = getByMipLevel(s);
            if (mipData == null) return false;
            for (var img : mipData) {
                if (img == null) return false;
            }
            return true;
        }).toList();

        if (validAnimated.isEmpty()) return;

        int spriteUboSize = Mth.roundToward(SpriteContents.UBO_SIZE, device.getDeviceInfo().limits().minUniformOffsetAlignment());
        int uboBlockSize = spriteUboSize * mipLevelCount;
        ByteBuffer uboBuffer = MemoryUtil.memAlloc(validAnimated.size() * uboBlockSize);
        int animationIndex = 0;

        for (var sprite : validAnimated) {
            sprite.uploadSpriteUbo(uboBuffer, animationIndex * uboBlockSize, maxMipLevel, atlasWidth, atlasHeight, spriteUboSize);
            animationIndex++;
        }

        GpuBuffer spriteUbos = device.createBuffer(() -> location + " sprite UBOs", 128, uboBuffer);
        animationIndex = 0;
        List<SpriteContents.AnimationState> newStates = new ArrayList<>();

        for (var sprite : validAnimated) {
            var state = sprite.createAnimationState(spriteUbos.slice(animationIndex * uboBlockSize, uboBlockSize), spriteUboSize);
            animationIndex++;
            if (state != null) newStates.add(state);
        }

        atlasAcc.setSpriteUbos(spriteUbos);
        atlasAcc.setAnimatedTexturesStates(newStates);
        MemoryUtil.memFree(uboBuffer);
    }

    private static void uploadToGpu(TextureAtlas atlas, List<TextureAtlasSprite> sprites) {
        GpuTexture atlasTexture = getTexture(atlas);
        if (atlasTexture == null) return;
        int maxMip = getMaxMipLevel(atlas);

        for (var sprite : sprites) {
            if (sprite.isAnimated()) continue;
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
        return ((TextureAtlasSpriteAccessor) sprite).getPadding();
    }

    public static void resetBackup() {
        originalRegions.clear();
        originalPixelData.clear();
    }

    private static NativeImage[] getByMipLevel(TextureAtlasSprite sprite) {
        return ((SpriteContentsAccessor) sprite.contents()).getByMipLevel();
    }

    private static void setByMipLevel(TextureAtlasSprite sprite, NativeImage[] data) {
        ((SpriteContentsAccessor) sprite.contents()).setByMipLevel(data);
    }

    private static GpuTexture getTexture(TextureAtlas atlas) {
        return ((AbstractTextureAccessor) atlas).getTexture();
    }

    private static Map<Identifier, TextureAtlasSprite> getTexturesByName(TextureAtlas atlas) {
        return ((TextureAtlasAccessor) atlas).getTexturesByName();
    }

    private static int getMaxMipLevel(TextureAtlas atlas) {
        return ((TextureAtlasAccessor) atlas).getMaxMipLevel();
    }
}
