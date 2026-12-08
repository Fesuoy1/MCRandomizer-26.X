package fesuoy.mods.randomsounds.mixin;

import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.client.renderer.texture.TextureProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.client.renderer.texture.TextureManager$Entry")
public interface TextureManagerEntryAccessor {
    @Accessor("current")
    TextureHandle getCurrent();

    @Accessor("current")
    void setCurrent(TextureHandle current);

    @Accessor("provider")
    TextureProvider<?, ?> getProvider();
}
