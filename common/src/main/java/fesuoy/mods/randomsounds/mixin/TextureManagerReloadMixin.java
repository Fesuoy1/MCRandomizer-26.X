package fesuoy.mods.randomsounds.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import fesuoy.mods.randomsounds.randomizer.TextureRandomizer;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.concurrent.CompletableFuture;

@Mixin(TextureManager.class)
public class TextureManagerReloadMixin {
    @Shadow @Final
    private ResourceManager resourceManager;

    @ModifyReturnValue(method = "reload", at = @At("RETURN"))
    private CompletableFuture<Void> onReload(CompletableFuture<Void> original) {
        TextureManager self = (TextureManager) (Object) this;
        return original.thenRun(() -> {
            TextureRandomizer.rebuild(self, this.resourceManager);
        });
    }
}
