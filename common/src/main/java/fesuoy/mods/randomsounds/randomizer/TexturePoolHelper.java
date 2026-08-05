package fesuoy.mods.randomsounds.randomizer;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Transparency;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.MipmapGenerator;
import net.minecraft.client.renderer.texture.MipmapStrategy;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

import java.util.ArrayList;
import java.util.List;

public class TexturePoolHelper {
    public record PoolImage(Identifier id, NativeImage image, boolean animated, int frameWidth, int frameHeight, int frameCount) {}

    private static List<PoolImage> cachedNonAtlasPool = null;

    static List<PoolImage> everythingPool() {
        List<PoolImage> pool = new ArrayList<>();
        pool.addAll(TextureAtlasRandomizer.snapshotOriginalSpritePixels());
        pool.addAll(nonAtlasTexturePool());
        pool.sort((a, b) -> a.id.toString().compareTo(b.id.toString()));
        return pool;
    }

    static List<PoolImage> nonAtlasTexturePool() {
        if (cachedNonAtlasPool != null) return cachedNonAtlasPool;
        cachedNonAtlasPool = buildNonAtlasPool();
        return cachedNonAtlasPool;
    }

    private static List<PoolImage> buildNonAtlasPool() {
        List<PoolImage> pool = new ArrayList<>();
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) return pool;
        ResourceManager resourceManager = mc.getResourceManager();
        if (resourceManager == null) return pool;

        try {
            var resources = resourceManager.listResources("textures", id -> id.getPath().endsWith(".png"));
            for (var entry : resources.entrySet()) {
                Identifier id = entry.getKey();
                if (id.getPath().startsWith("textures/atlas/")) continue;
                try {
                    NativeImage image = NativeImage.read(entry.getValue().open());
                    pool.add(new PoolImage(id, asRgba(image), false, image.getWidth(), image.getHeight(), 1));
                } catch (Exception ignored) {
                }
            }
        } catch (Exception ignored) {
        }
        return pool;
    }

    static NativeImage asRgba(NativeImage image) {
        if (image.format() == NativeImage.Format.RGBA) return image;
        NativeImage rgba = new NativeImage(NativeImage.Format.RGBA, image.getWidth(), image.getHeight(), false);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                rgba.setPixel(x, y, image.getPixel(x, y));
            }
        }
        image.close();
        return rgba;
    }

    public static NativeImage resize(NativeImage src, int w, int h) {
        NativeImage dst = new NativeImage(src.format(), w, h, false);
        int srcW = src.getWidth();
        int srcH = src.getHeight();
        for (int y = 0; y < h; y++) {
            int srcY = y * srcH / h;
            for (int x = 0; x < w; x++) {
                int srcX = x * srcW / w;
                dst.setPixel(x, y, src.getPixel(srcX, srcY));
            }
        }
        return dst;
    }

    public static NativeImage[] buildMips(Identifier name, NativeImage mip0, int levels) {
        if (levels <= 1) return new NativeImage[]{mip0};
        Transparency transparency = mip0.computeTransparency();
        return MipmapGenerator.generateMipLevels(name, new NativeImage[]{mip0}, levels - 1, MipmapStrategy.AUTO, 0.0f, transparency);
    }

    @SuppressWarnings("resource")
    public static NativeImage deepCopy(NativeImage src) {
        NativeImage copy = new NativeImage(src.format(), src.getWidth(), src.getHeight(), false);
        for (int y = 0; y < src.getHeight(); y++) {
            for (int x = 0; x < src.getWidth(); x++) {
                copy.setPixel(x, y, src.getPixel(x, y));
            }
        }
        return copy;
    }

    @SuppressWarnings("resource")
    public static NativeImage copyRegion(NativeImage src, int sx, int sy, int w, int h) {
        NativeImage region = new NativeImage(NativeImage.Format.RGBA, w, h, false);
        for (int y = 0; y < h; y++) {
            int rowY = sy + y;
            if (rowY < 0 || rowY >= src.getHeight()) continue;
            for (int x = 0; x < w; x++) {
                int colX = sx + x;
                if (colX < 0 || colX >= src.getWidth()) continue;
                region.setPixel(x, y, src.getPixel(colX, rowY));
            }
        }
        return region;
    }

    public static void blit(NativeImage dst, int dx, int dy, NativeImage src) {
        for (int y = 0; y < src.getHeight(); y++) {
            int dstY = dy + y;
            if (dstY < 0 || dstY >= dst.getHeight()) continue;
            for (int x = 0; x < src.getWidth(); x++) {
                int dstX = dx + x;
                if (dstX < 0 || dstX >= dst.getWidth()) continue;
                dst.setPixel(dstX, dstY, src.getPixel(x, y));
            }
        }
    }
}
