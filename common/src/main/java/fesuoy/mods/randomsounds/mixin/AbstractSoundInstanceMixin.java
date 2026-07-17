package fesuoy.mods.randomsounds.mixin;

import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(AbstractSoundInstance.class)
public class AbstractSoundInstanceMixin {
    @ModifyArg(
        method = "resolve(Lnet/minecraft/client/sounds/SoundManager;)Lnet/minecraft/client/sounds/WeighedSoundEvents;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/WeighedSoundEvents;getSound(Lnet/minecraft/util/RandomSource;)Lnet/minecraft/client/resources/sounds/Sound;"),
        index = 0
    )
    private RandomSource modifyGetSoundRandom(RandomSource original) {
        return original;
    }
}
