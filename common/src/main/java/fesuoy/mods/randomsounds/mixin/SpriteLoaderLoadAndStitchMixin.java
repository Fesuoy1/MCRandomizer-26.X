package fesuoy.mods.randomsounds.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import fesuoy.mods.randomsounds.randomizer.TextureAtlasRandomizer;
import net.minecraft.client.renderer.texture.SpriteLoader;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.resources.Identifier;

import java.util.concurrent.CompletableFuture;

@Mixin(SpriteLoader.class)
public class SpriteLoaderLoadAndStitchMixin {
    @Shadow @Final
    private Identifier location;

    @ModifyReturnValue(method = "loadAndStitch", at = @At("RETURN"))
    private CompletableFuture<SpriteLoader.Preparations> onLoadAndStitch(CompletableFuture<SpriteLoader.Preparations> original) {
        return original.thenCompose(preparations ->
            preparations.readyForUpload().thenApply(unused -> {
                TextureAtlasRandomizer.saveOriginal(preparations.regions(), this.location);
                TextureAtlasRandomizer.shuffleRegions(preparations.regions(), this.location);
                return preparations;
            })
        );
    }
}
