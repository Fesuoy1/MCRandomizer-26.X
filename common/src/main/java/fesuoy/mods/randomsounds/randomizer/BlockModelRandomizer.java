package fesuoy.mods.randomsounds.randomizer;

import fesuoy.mods.randomsounds.config.ShuffleScope;
import fesuoy.mods.randomsounds.mixin.BlockStateModelSetAccessor;
import fesuoy.mods.randomsounds.RandomSounds;
import fesuoy.mods.randomsounds.randomizer.SeedManager.RandomizerType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BlockModelRandomizer {
    private static Map<BlockState, BlockStateModel> shuffleMap = Map.of();

    public static void shuffle() {
        if (!SeedManager.shouldRandomize(RandomizerType.BLOCK_MODELS)) {
            shuffleMap = Map.of();
            return;
        }

        ShuffleScope scope = SeedManager.getShuffleScope(RandomizerType.BLOCK_MODELS);

        var modelSet = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
        Map<BlockState, BlockStateModel> modelByState = ((BlockStateModelSetAccessor) modelSet).getModelByState();
        if (modelByState == null || modelByState.size() < 2) {
            shuffleMap = Map.of();
            return;
        }

        Map<String, List<Map.Entry<BlockState, BlockStateModel>>> groups = new LinkedHashMap<>();
        for (var entry : modelByState.entrySet()) {
            groups.computeIfAbsent(groupKey(entry.getKey(), scope), k -> new ArrayList<>()).add(entry);
        }

        Map<BlockState, BlockStateModel> newMap = new HashMap<>();
        for (var group : groups.entrySet()) {
            shuffleGroup(group.getKey(), group.getValue(), newMap);
        }
        shuffleMap = newMap;
    }

    private static void shuffleGroup(String groupKey, List<Map.Entry<BlockState, BlockStateModel>> group, Map<BlockState, BlockStateModel> out) {
        var models = new ArrayList<BlockStateModel>(group.size());
        for (var entry : group) models.add(entry.getValue());

        if (models.size() >= 2) {
            RandomSource random = SeedManager.getForked(
                Identifier.fromNamespaceAndPath(RandomSounds.MOD_ID, "block_model_shuffle_" + groupKey), RandomizerType.BLOCK_MODELS);
            for (int i = models.size() - 1; i > 0; i--) {
                int j = random.nextInt(i + 1);
                var temp = models.get(i);
                models.set(i, models.get(j));
                models.set(j, temp);
            }
        }

        for (int i = 0; i < group.size(); i++) {
            out.put(group.get(i).getKey(), models.get(i));
        }
    }

    public static BlockStateModel getShuffledModel(BlockState state, BlockStateModel original) {
        return shuffleMap.getOrDefault(state, original);
    }

    private static String groupKey(BlockState state, ShuffleScope scope) {
        if (scope == ShuffleScope.PER_NAMESPACE) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            return id == null ? "unknown" : id.getNamespace();
        }
        return "global";
    }
}
