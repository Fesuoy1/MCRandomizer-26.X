package fesuoy.mods.randomsounds.mixin;

import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;
import java.util.Map;

@Mixin(TextureAtlas.class)
public interface TextureAtlasAccessor {
    @Accessor("texturesByName")
    Map<Identifier, TextureAtlasSprite> getTexturesByName();

    @Accessor("texturesByName")
    void setTexturesByName(Map<Identifier, TextureAtlasSprite> texturesByName);

    @Accessor("maxMipLevel")
    int getMaxMipLevel();

    @Accessor("location")
    Identifier getLocation();

    @Accessor("width")
    int getWidth();

    @Accessor("height")
    int getHeight();

    @Accessor("mipViews")
    GpuTextureView[] getMipViews();

    @Accessor("mipViews")
    void setMipViews(GpuTextureView[] mipViews);

    @Accessor("sprites")
    List<TextureAtlasSprite> getSprites();

    @Accessor("sprites")
    void setSprites(List<TextureAtlasSprite> sprites);

    @Accessor("animatedTexturesStates")
    List<?> getAnimatedTexturesStates();

    @Accessor("animatedTexturesStates")
    void setAnimatedTexturesStates(List<?> animatedTexturesStates);

    @Accessor("spriteUbos")
    com.mojang.blaze3d.buffers.GpuBuffer getSpriteUbos();

    @Accessor("spriteUbos")
    void setSpriteUbos(com.mojang.blaze3d.buffers.GpuBuffer spriteUbos);

    @Accessor("missingSprite")
    TextureAtlasSprite getMissingSprite();

    @Accessor("missingSprite")
    void setMissingSprite(TextureAtlasSprite missingSprite);

    @Accessor("mipLevelCount")
    int getMipLevelCount();
}
