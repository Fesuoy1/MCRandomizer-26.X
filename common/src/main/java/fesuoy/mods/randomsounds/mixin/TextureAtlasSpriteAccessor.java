package fesuoy.mods.randomsounds.mixin;

import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(TextureAtlasSprite.class)
public interface TextureAtlasSpriteAccessor {
    @Mutable
    @Accessor("contents")
    SpriteContents getContents();

    @Mutable
    @Accessor("contents")
    void setContents(SpriteContents contents);
}