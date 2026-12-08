package fesuoy.mods.randomsounds.mixin;

import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;
import java.util.Map;

@Mixin(TextureAtlas.class)
public interface TextureAtlasAccessor {
    @Accessor("texturesByName")
    Map<Identifier, TextureAtlasSprite> getTexturesByName();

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

    @Accessor("animatedTexturesStates")
    List<?> getAnimatedTexturesStates();

    @Accessor("animatedTexturesStates")
    void setAnimatedTexturesStates(List<?> animatedTexturesStates);

    @Accessor("spriteUbos")
    com.mojang.renderpearl.api.buffers.GpuBuffer getSpriteUbos();

    @Accessor("spriteUbos")
    void setSpriteUbos(com.mojang.renderpearl.api.buffers.GpuBuffer spriteUbos);

    @Accessor("mipLevelCount")
    int getMipLevelCount();

    @Accessor("texture")
    TextureResources getTextureResources();

    @Accessor("texture")
    void setTextureResources(TextureResources texture);

    @Invoker("uploadInitialContents")
    void invokeUploadInitialContents();
}
