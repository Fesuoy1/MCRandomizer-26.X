package fesuoy.mods.randomsounds.randomizer;

import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.IdentityHashMap;

public final class BlockModelShuffleState {
    private static volatile @Nullable IdentityHashMap<BlockState, BlockStateModel> shuffledModels;

    public static void set(IdentityHashMap<BlockState, BlockStateModel> models) {
        shuffledModels = models;
    }

    public static void clear() {
        shuffledModels = null;
    }

    public static @Nullable IdentityHashMap<BlockState, BlockStateModel> get() {
        return shuffledModels;
    }

    private BlockModelShuffleState() {
    }
}
