package fesuoy.mods.randomsounds.mixin;

import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.texture.AbstractTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractTexture.class)
public interface AbstractTextureAccessor {
    @Accessor("texture")
    GpuTexture getTexture();

    @Accessor("texture")
    void setTexture(GpuTexture texture);

    @Accessor("textureView")
    GpuTextureView getTextureView();

    @Accessor("textureView")
    void setTextureView(GpuTextureView textureView);
}
