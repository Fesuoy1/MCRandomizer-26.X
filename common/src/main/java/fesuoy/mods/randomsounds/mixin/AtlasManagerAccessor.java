package fesuoy.mods.randomsounds.mixin;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.AtlasManager;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(AtlasManager.class)
public interface AtlasManagerAccessor {
    @Accessor("spriteLookup")
    Map<SpriteId, TextureAtlasSprite> getSpriteLookup();

    @Accessor("spriteLookup")
    void setSpriteLookup(Map<SpriteId, TextureAtlasSprite> spriteLookup);
}
