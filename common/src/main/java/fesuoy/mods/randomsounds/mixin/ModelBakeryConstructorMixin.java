package fesuoy.mods.randomsounds.mixin;

import fesuoy.mods.randomsounds.randomizer.BlockModelRandomizer;
import fesuoy.mods.randomsounds.randomizer.SeedManager;
import fesuoy.mods.randomsounds.randomizer.SeedManager.RandomizerType;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(ModelBakery.class)
public class ModelBakeryConstructorMixin {
    @Shadow @Final private Map<Identifier, ResolvedModel> resolvedModels;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void shuffleGeometryOnBake(CallbackInfo ci) {
        if (SeedManager.shouldRandomize(RandomizerType.BLOCK_MODELS)) {
            BlockModelRandomizer.shuffleGeometry(this.resolvedModels);
        }
    }
}
