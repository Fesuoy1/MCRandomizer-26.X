package fesuoy.mods.randomsounds.mixin;

import fesuoy.mods.randomsounds.randomizer.SoundRandomizer;
import fesuoy.mods.randomsounds.randomizer.TextureRandomizer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SoundManager.class)
public class SoundManagerApplyMixin {
    @Inject(method = "apply(Lnet/minecraft/client/sounds/SoundManager$Preparations;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V", at = @At("TAIL"))
    private void onApply(SoundManager.Preparations preparations, ResourceManager manager, ProfilerFiller profiler, CallbackInfo ci) {
        var textureManager = Minecraft.getInstance().getTextureManager();
        SoundRandomizer.shuffle((SoundManager) (Object) this);
        TextureRandomizer.rebuild(textureManager, manager);
    }
}
