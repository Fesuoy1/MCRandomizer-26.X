package fesuoy.mods.randomsounds.mixin;

import fesuoy.mods.randomsounds.randomizer.BlockModelShuffleState;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.IdentityHashMap;

@Mixin(BlockStateModelSet.class)
public class BlockStateModelSetMixin {
    @Shadow
    private BlockStateModel missingModel;

    @Inject(method = "get", at = @At("HEAD"), cancellable = true)
    private void onGet(BlockState state, CallbackInfoReturnable<BlockStateModel> cir) {
        IdentityHashMap<BlockState, BlockStateModel> shuffled = BlockModelShuffleState.get();
        if (shuffled != null && missingModel != null) {
            cir.setReturnValue(shuffled.getOrDefault(state, missingModel));
        }
    }
}
