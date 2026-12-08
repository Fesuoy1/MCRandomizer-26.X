package fesuoy.mods.randomsounds.randomizer;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import fesuoy.mods.randomsounds.RandomSounds;
import fesuoy.mods.randomsounds.mixin.GameRendererAccessor;
import fesuoy.mods.randomsounds.mixin.GuiRendererAccessor;
import fesuoy.mods.randomsounds.mixin.MinecraftAccessor;
import fesuoy.mods.randomsounds.mixin.SpriteContentsAccessor;
import fesuoy.mods.randomsounds.mixin.TextureAtlasAccessor;
import fesuoy.mods.randomsounds.mixin.TextureAtlasSpriteAccessor;
import fesuoy.mods.randomsounds.randomizer.SeedManager.RandomizerType;
import fesuoy.mods.randomsounds.randomizer.TexturePoolHelper.PoolImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.GuiItemAtlas;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import net.minecraft.util.Mth;
import net.minecraft.client.renderer.texture.SpriteContents;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;

public class TextureAtlasRandomizer {
    private static Map<Identifier, Map<Identifier, TextureAtlasSprite>> originalRegions = new LinkedHashMap<>();
    private static Map<Identifier, NativeImage[]> originalPixelData = new HashMap<>();
    private static Map<Identifier, SpriteContents> originalContents = new HashMap<>();
    private static Map<Identifier, Integer> originalFrameTimes = new HashMap<>();
    private static Set<Identifier> animatedSpriteNames = new HashSet<>();

    private static final String SALT_PREFIX = "atlas_";
    private static final Object LOAD_LOCK = new Object();

    public static void saveOriginal(Map<Identifier, TextureAtlasSprite> regions, Identifier atlasLocation) {
        synchronized (LOAD_LOCK) {
            originalRegions.put(atlasLocation, new LinkedHashMap<>(regions));
            for (var sprite : regions.values()) {
                if (sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation())) continue;
                SpriteContents contents = sprite.contents();
                originalContents.put(contents.name(), contents);
                if (sprite.isAnimated()) {
                    animatedSpriteNames.add(contents.name());
                    Integer time = firstFrameTime(contents);
                    if (time != null) originalFrameTimes.put(contents.name(), time);
                }
                NativeImage[] mipData = getByMipLevel(contents);
                if (mipData != null) {
                    originalPixelData.put(contents.name(), deepCloneMipData(mipData));
                }
            }
        }
    }

    private static Integer firstFrameTime(SpriteContents contents) {
        try {
            Object animated = readPrivateField(contents, "animatedTexture");
            if (animated == null) return null;
            List<?> frames = (List<?>) readPrivateField(animated, "frames");
            if (frames == null || frames.isEmpty()) return null;
            Object time = readPrivateField(frames.get(0), "time");
            return time instanceof Integer i ? i : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    private static Object readPrivateField(Object instance, String name) {
        try {
            java.lang.reflect.Field field = instance.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.get(instance);
        } catch (Exception ignored) {
            return null;
        }
    }

    public static List<PoolImage> snapshotOriginalSpritePixels() {
        List<Map.Entry<Identifier, NativeImage[]>> snapshot;
        synchronized (LOAD_LOCK) {
            snapshot = new ArrayList<>(originalPixelData.entrySet());
        }
        List<PoolImage> result = new ArrayList<>();
        for (var entry : snapshot) {
            NativeImage[] mipData = entry.getValue();
            if (mipData == null || mipData.length == 0 || mipData[0] == null) continue;
            NativeImage copy = TexturePoolHelper.deepCopy(mipData[0]);
            Identifier name = entry.getKey();
            boolean animated;
            synchronized (LOAD_LOCK) {
                animated = animatedSpriteNames.contains(name);
            }
            if (animated) {
                int fw, fh;
                synchronized (LOAD_LOCK) {
                    TextureAtlasSprite sprite = findSpriteByName(name);
                    fw = sprite != null ? Math.max(1, sprite.contents().width()) : 1;
                    fh = sprite != null ? Math.max(1, sprite.contents().height()) : 1;
                }
                int fc = Math.max(1, (copy.getWidth() / fw) * (copy.getHeight() / fh));
                result.add(new PoolImage(name, copy, true, fw, fh, fc));
            } else {
                result.add(new PoolImage(name, copy, false, copy.getWidth(), copy.getHeight(), 1));
            }
        }
        return result;
    }

    private static synchronized TextureAtlasSprite findSpriteByName(Identifier name) {
        for (var regions : originalRegions.values()) {
            TextureAtlasSprite sprite = regions.get(name);
            if (sprite != null) return sprite;
        }
        return null;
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

        if (SeedManager.isAtlasEverything()) {
            applyEverythingShuffle(sprites, atlasLocation);
            return;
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

    private static void applyEverythingShuffle(List<TextureAtlasSprite> sprites, Identifier atlasLocation) {
        List<PoolImage> pool = TexturePoolHelper.everythingPool();
        if (pool.isEmpty()) return;

        boolean sameSizeOnly = SeedManager.isAtlasShuffleSameSizeOnly();
        Identifier saltBase = Identifier.fromNamespaceAndPath(RandomSounds.MOD_ID,
            SALT_PREFIX + "everything_" + atlasLocation.getPath().replace('/', '_'));

        for (var sprite : sprites) {
            if (sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation())) continue;

            String spriteSalt = sprite.contents().name().toString().replace(':', '_').replace('/', '_');
            RandomSource random = SeedManager.getForked(
                Identifier.fromNamespaceAndPath(saltBase.getNamespace(), saltBase.getPath() + "_" + spriteSalt),
                RandomizerType.ATLAS);

            if (sprite.isAnimated()) {
                shuffleAnimatedSprite(sprite, pool, random);
            } else {
                shuffleStaticSprite(sprite, pool, sameSizeOnly, random);
            }
        }
    }

    private static void shuffleAnimatedSprite(TextureAtlasSprite sprite, List<PoolImage> pool, RandomSource random) {
        List<PoolImage> candidates = new ArrayList<>();
        for (PoolImage pi : pool) {
            if (pi.animated()) candidates.add(pi);
        }
        if (candidates.isEmpty()) return;

        PoolImage source = candidates.get(random.nextInt(candidates.size()));
        repackAnimated(sprite, source);
    }

    private static void shuffleStaticSprite(TextureAtlasSprite sprite, List<PoolImage> pool, boolean sameSizeOnly, RandomSource random) {
        int spriteW = sprite.contents().width();
        int spriteH = sprite.contents().height();

        List<PoolImage> candidates = new ArrayList<>();
        for (PoolImage pi : pool) {
            if (pi.animated()) continue;
            if (sameSizeOnly && (pi.image().getWidth() != spriteW || pi.image().getHeight() != spriteH)) continue;
            candidates.add(pi);
        }
        if (candidates.isEmpty()) return;

        PoolImage source = candidates.get(random.nextInt(candidates.size()));

        NativeImage mip0 = TexturePoolHelper.deepCopy(source.image());
        if (mip0.getWidth() != spriteW || mip0.getHeight() != spriteH) {
            NativeImage resized = TexturePoolHelper.resize(mip0, spriteW, spriteH);
            mip0.close();
            mip0 = resized;
        }

        int mipLevels = getByMipLevel(sprite).length;
        NativeImage[] mips = TexturePoolHelper.buildMips(sprite.contents().name(), mip0, mipLevels);
        setByMipLevel(sprite, mips);
    }

    private static void repackAnimated(TextureAtlasSprite target, PoolImage source) {
        SpriteContents contents = target.contents();
        NativeImage[] currentMips = getByMipLevel(target);
        if (currentMips == null || currentMips.length == 0 || currentMips[0] == null) return;

        int fw = contents.width();
        int fh = contents.height();
        NativeImage targetSheet = currentMips[0];
        int fullW = targetSheet.getWidth();
        int fullH = targetSheet.getHeight();
        int targetRowSize = Math.max(1, fullW / fw);
        int T = Math.max(1, (fullW / fw) * (fullH / fh));
        if (T < 2) return;

        NativeImage sourceSheet = source.image();
        int sfw = source.frameWidth();
        int sfh = source.frameHeight();
        if (sfw <= 0 || sfh <= 0) return;
        int S = Math.max(1, source.frameCount());
        int sourceRowSize = Math.max(1, sourceSheet.getWidth() / sfw);

        NativeImage[] srcFrames = new NativeImage[S];
        for (int f = 0; f < S; f++) {
            int fx = (f % sourceRowSize) * sfw;
            int fy = (f / sourceRowSize) * sfh;
            NativeImage frame = TexturePoolHelper.copyRegion(sourceSheet, fx, fy, sfw, sfh);
            if (frame.getWidth() != fw || frame.getHeight() != fh) {
                NativeImage resized = TexturePoolHelper.resize(frame, fw, fh);
                frame.close();
                frame = resized;
            }
            srcFrames[f] = frame;
        }

        NativeImage newSheet = new NativeImage(NativeImage.Format.RGBA, fullW, fullH, false);
        for (int j = 0; j < T; j++) {
            int f = Math.min(S - 1, (j * S) / T);
            int jx = (j % targetRowSize) * fw;
            int jy = (j / targetRowSize) * fh;
            TexturePoolHelper.blit(newSheet, jx, jy, srcFrames[f]);
        }
        for (NativeImage frame : srcFrames) frame.close();

        int mipLevels = currentMips.length;
        NativeImage[] mips = TexturePoolHelper.buildMips(contents.name(), newSheet, mipLevels);

        Integer origTime = originalFrameTimes.get(contents.name());
        if (origTime == null || origTime <= 0) {
            for (NativeImage img : mips) {
                if (img != newSheet) img.close();
            }
            return;
        }
        int newTime = Math.max(1, (int) Math.round((double) origTime * S / T));
        AnimationMetadataSection metadata = new AnimationMetadataSection(Optional.empty(), Optional.empty(), Optional.empty(), newTime, false);
        SpriteContents newContents = new SpriteContents(contents.name(), new FrameSize(fw, fh), newSheet,
            Optional.of(metadata), List.of(), Optional.empty());
        setByMipLevel(newContents, mips);
        ((TextureAtlasSpriteAccessor) target).setContents(newContents);
    }

    @SuppressWarnings("deprecation")
	public static void rehash() {
        if (originalRegions.isEmpty()) return;

        var mc = Minecraft.getInstance();
        var atlasManager = ((MinecraftAccessor) mc).getAtlasManager();
        if (atlasManager == null) return;
        boolean[] itemsAtlasModified = {false};

        atlasManager.forEach((definitionId, atlas) -> {
            Identifier atlasLocation = ((TextureAtlasAccessor) atlas).getLocation();
            if (atlasLocation == null) return;

            var texturesByName = getTexturesByName(atlas);
            if (texturesByName == null || texturesByName.size() < 2) return;

            var sprites = new ArrayList<>(texturesByName.values().stream()
                .filter(s -> !s.contents().name().equals(MissingTextureAtlasSprite.getLocation()))
                .toList());
            if (sprites.size() < 2) return;

            if (SeedManager.shouldRandomize(RandomizerType.ATLAS) && SeedManager.isAtlasInScope(atlasLocation)) {
                applyShuffle(atlas, atlasLocation, sprites);
            } else {
                forceRestore(atlas, atlasLocation);
            }

            if (atlasLocation.equals(TextureAtlas.LOCATION_ITEMS)) {
                itemsAtlasModified[0] = true;
            }
        });

        if (itemsAtlasModified[0]) {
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
        boolean crossSize = !SeedManager.isAtlasShuffleSameSizeOnly();
        boolean[] visited = new boolean[indices.size()];

        for (int start = 0; start < indices.size(); start++) {
            if (visited[start] || targetToSource[start] == start) continue;

            int globalStart = indices.get(start);
            NativeImage startImage = levelImages[globalStart];
            if (startImage == null) continue;

            byte[] temp = readImageBytes(startImage);
            int startW = startImage.getWidth();
            int startH = startImage.getHeight();

            int prev = start;
            int curr = targetToSource[start];
            visited[prev] = true;

            while (curr != start) {
                int globalCurr = indices.get(curr);
                NativeImage srcImage = levelImages[globalCurr];
                NativeImage destImage = levelImages[indices.get(prev)];
                if (srcImage != null && destImage != null) {
                    if (startW == srcImage.getWidth() && startH == srcImage.getHeight() && startW == destImage.getWidth() && startH == destImage.getHeight()) {
                        copyNativeImage(srcImage, destImage);
                    } else if (crossSize) {
                        copyResized(srcImage, destImage);
                    }
                }
                visited[curr] = true;
                prev = curr;
                curr = targetToSource[curr];
            }

            int globalPrev = indices.get(prev);
            NativeImage finalDest = levelImages[globalPrev];
            if (finalDest != null) {
                if (startW == finalDest.getWidth() && startH == finalDest.getHeight()) {
                    writeImageBytes(finalDest, temp);
                } else if (crossSize) {
                    writeResizedBytes(finalDest, startW, startH, temp);
                }
            }
        }
    }

    private static void copyResized(NativeImage from, NativeImage to) {
        int w = to.getWidth();
        int h = to.getHeight();
        NativeImage temp = TexturePoolHelper.resize(from, w, h);
        copyNativeImage(temp, to);
        temp.close();
    }

    private static void writeResizedBytes(NativeImage img, int origW, int origH, byte[] origData) {
        NativeImage temp = new NativeImage(NativeImage.Format.RGBA, origW, origH, false);
        ByteBuffer buf = temp.getPixelBytes();
        buf.put(0, origData, 0, Math.min(origData.length, buf.remaining()));
        NativeImage resized = TexturePoolHelper.resize(temp, img.getWidth(), img.getHeight());
        copyNativeImage(resized, img);
        temp.close();
        resized.close();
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
        restoreOriginalData(sprites);

        if (SeedManager.isAtlasEverything()) {
            applyEverythingShuffle(sprites, atlasLocation);
            recreateAndUploadGpuTexture(atlas);
            return;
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

    private static void restoreOriginalData(List<TextureAtlasSprite> sprites) {
        for (var sprite : sprites) {
            Identifier name = sprite.contents().name();
            SpriteContents original = originalContents.get(name);
            if (original != null && original != sprite.contents()) {
                ((TextureAtlasSpriteAccessor) sprite).setContents(original);
            }
            NativeImage[] pixels = originalPixelData.get(name);
            if (pixels != null) {
                setByMipLevel(sprite, deepCloneMipData(pixels));
            }
        }
    }

    private static void forceRestore(TextureAtlas atlas, Identifier atlasLocation) {
        Map<Identifier, TextureAtlasSprite> originalMap = originalRegions.get(atlasLocation);
        if (originalMap == null) return;

        restoreOriginalData(new ArrayList<>(originalMap.values()));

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
        GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        TextureResources newResources = new TextureResources(newTexture, newTextureView, sampler);
        GpuTextureView[] newMipViews = new GpuTextureView[maxMip + 1];
        for (int level = 0; level <= maxMip; level++) {
            newMipViews[level] = device.createTextureView(newTexture, level, 1);
        }

        var atlasAcc = (TextureAtlasAccessor) atlas;
        TextureResources oldResources = atlasAcc.getTextureResources();
        GpuTextureView[] oldMipViews = atlasAcc.getMipViews();

        try {
            atlasAcc.setTextureResources(newResources);
            atlasAcc.setMipViews(newMipViews);
            Minecraft.getInstance().getTextureManager().registerProvider(atlasLocation, new ExternalTextureProvider(newResources));

            if (oldResources != null) oldResources.close();
            if (oldMipViews != null) {
                for (GpuTextureView v : oldMipViews) if (v != null) v.close();
            }
        } catch (Exception e) {
            try { newResources.close(); } catch (Exception ignored) {}
            for (GpuTextureView v : newMipViews) if (v != null) v.close();
            return;
        }

        reuploadAnimatedSprites(atlas);

        ((TextureAtlasAccessor) atlas).invokeUploadInitialContents();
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

    private static NativeImage[] getByMipLevel(TextureAtlasSprite sprite) {
        return ((SpriteContentsAccessor) sprite.contents()).getByMipLevel();
    }

    private static NativeImage[] getByMipLevel(SpriteContents contents) {
        return ((SpriteContentsAccessor) contents).getByMipLevel();
    }

    private static void setByMipLevel(TextureAtlasSprite sprite, NativeImage[] data) {
        ((SpriteContentsAccessor) sprite.contents()).setByMipLevel(data);
    }

    private static void setByMipLevel(SpriteContents contents, NativeImage[] data) {
        ((SpriteContentsAccessor) contents).setByMipLevel(data);
    }

    private static Map<Identifier, TextureAtlasSprite> getTexturesByName(TextureAtlas atlas) {
        return ((TextureAtlasAccessor) atlas).getTexturesByName();
    }

    private static int getMaxMipLevel(TextureAtlas atlas) {
        return ((TextureAtlasAccessor) atlas).getMaxMipLevel();
    }
}
