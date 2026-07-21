package fesuoy.mods.randomsounds.randomizer;

import fesuoy.mods.randomsounds.config.ShuffleScope;
import fesuoy.mods.randomsounds.randomizer.BlockModelShuffleState;
import fesuoy.mods.randomsounds.RandomSounds;
import fesuoy.mods.randomsounds.randomizer.SeedManager.RandomizerType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BlockModelRandomizer {
    private static IdentityHashMap<BlockState, BlockStateModel> originalBackup = null;

    @SuppressWarnings("unchecked")
    private static Map<BlockState, BlockStateModel> getModelByStateMap() {
        try {
            BlockStateModelSet currentSet = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
            // TODO: use accessors instead of reflections
            Field f = BlockStateModelSet.class.getDeclaredField("modelByState");
            f.setAccessible(true);
            return (Map<BlockState, BlockStateModel>) f.get(currentSet);
        } catch (Exception e) {
            RandomSounds.LOGGER.error("Failed to access modelByState", e);
            return null;
        }
    }

    public static void shuffle() {
        if (!SeedManager.shouldRandomize(RandomizerType.BLOCK_MODELS)) return;

        Map<BlockState, BlockStateModel> modelByState = getModelByStateMap();
        if (modelByState == null || modelByState.size() < 2) return;

        if (originalBackup == null) {
            originalBackup = new IdentityHashMap<>(modelByState);
        }

        ShuffleScope scope = SeedManager.getShuffleScope(RandomizerType.BLOCK_MODELS);

        List<BlockState> keys = new ArrayList<>(modelByState.keySet());
        Map<BlockState, BlockStateModel> workingMap = new IdentityHashMap<>(modelByState);

        Map<String, List<Integer>> groups = new LinkedHashMap<>();
        for (int i = 0; i < keys.size(); i++) {
            groups.computeIfAbsent(groupKey(keys.get(i), scope), k -> new ArrayList<>()).add(i);
        }

        for (var group : groups.entrySet()) {
            var indices = group.getValue();
            var values = new ArrayList<>(indices.stream().map(idx -> workingMap.get(keys.get(idx))).toList());
            if (values.size() >= 2) {
                RandomSource random = SeedManager.getForked(
                    Identifier.fromNamespaceAndPath(RandomSounds.MOD_ID, "block_model_shuffle_" + group.getKey()), RandomizerType.BLOCK_MODELS);
                for (int i = values.size() - 1; i > 0; i--) {
                    int j = random.nextInt(i + 1);
                    var temp = values.get(i);
                    values.set(i, values.get(j));
                    values.set(j, temp);
                }
            }
            for (int i = 0; i < indices.size(); i++) {
                workingMap.put(keys.get(indices.get(i)), values.get(i));
            }
        }

        BlockModelShuffleState.set(new IdentityHashMap<>(workingMap));
    }

    public static void rehash() {
        ShuffleScope scope = SeedManager.getShuffleScope(RandomizerType.BLOCK_MODELS);
        if (scope == ShuffleScope.OFF) {
            restore();
            return;
        }
        restore();
        shuffle();
    }

    public static void resetBackup() {
        originalBackup = null;
    }

    private static void restore() {
        BlockModelShuffleState.clear();
        if (originalBackup == null) return;

        Map<BlockState, BlockStateModel> modelByState = getModelByStateMap();
        if (modelByState == null) return;

        modelByState.clear();
        modelByState.putAll(originalBackup);
        originalBackup = null;
    }

    private static String groupKey(BlockState state, ShuffleScope scope) {
        if (scope == ShuffleScope.PER_NAMESPACE) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            return id == null ? "unknown" : id.getNamespace();
        }
        return "global";
    }
}
