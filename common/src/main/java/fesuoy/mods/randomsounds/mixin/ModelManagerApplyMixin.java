package fesuoy.mods.randomsounds.mixin;

import fesuoy.mods.randomsounds.randomizer.BlockModelRandomizer;
import fesuoy.mods.randomsounds.randomizer.ItemModelRandomizer;
import net.minecraft.client.resources.model.ModelManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelManager.class)
public class ModelManagerApplyMixin {
    @Inject(method = "apply(Lnet/minecraft/client/resources/model/ModelManager$ReloadState;)V", at = @At("TAIL"))
    private void onApply(ModelManager.ReloadState preparations, CallbackInfo ci) {
        BlockModelRandomizer.shuffle();
        ItemModelRandomizer.shuffle();
    }
}
