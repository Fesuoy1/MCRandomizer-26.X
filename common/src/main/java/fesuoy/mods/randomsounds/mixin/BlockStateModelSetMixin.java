package fesuoy.mods.randomsounds.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import fesuoy.mods.randomsounds.randomizer.BlockModelRandomizer;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockStateModelSet.class)
public class BlockStateModelSetMixin {
    @ModifyReturnValue(
        method = "get(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/client/renderer/block/dispatch/BlockStateModel;",
        at = @At("RETURN")
    )
    private BlockStateModel onGet(BlockStateModel original, BlockState state) {
        return BlockModelRandomizer.getShuffledModel(state, original);
    }
}
