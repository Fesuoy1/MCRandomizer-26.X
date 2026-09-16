package fesuoy.mods.randomsounds.randomizer;

import fesuoy.mods.randomsounds.config.ShuffleScope;
import fesuoy.mods.randomsounds.mixin.BlockStateModelSetAccessor;
import fesuoy.mods.randomsounds.RandomSounds;
import fesuoy.mods.randomsounds.randomizer.SeedManager.RandomizerType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.client.resources.model.cuboid.CuboidModelElement;
import net.minecraft.client.resources.model.cuboid.MissingCuboidModel;
import net.minecraft.client.resources.model.cuboid.UnbakedCuboidGeometry;
import org.joml.Vector3fc;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BlockModelRandomizer {
    private static Map<BlockState, BlockStateModel> getModelByStateMap() {
        BlockStateModelSet currentSet = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
        return ((BlockStateModelSetAccessor) currentSet).getModelByState();
    }

    public static void shuffle() {
        if (!SeedManager.shouldRandomize(RandomizerType.BLOCK_MODELS)) return;

        Map<BlockState, BlockStateModel> modelByState = getModelByStateMap();
        if (modelByState == null || modelByState.size() < 2) return;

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
        if (SeedManager.shouldRandomize(RandomizerType.BLOCK_MODELS)) {
            shuffle();
        } else {
            BlockModelShuffleState.clear();
        }
        Minecraft.getInstance().reloadResourcePacks();
    }

    public static void shuffleGeometry(Map<Identifier, ResolvedModel> resolvedModels) {
        if (!SeedManager.shouldRandomize(RandomizerType.BLOCK_MODELS)) return;
        ShuffleScope scope = SeedManager.getShuffleScope(RandomizerType.BLOCK_MODELS);

        record ElementSlot(List<CuboidModelElement> list, int index) {}

        Map<String, List<ElementSlot>> groups = new LinkedHashMap<>();
        for (var entry : resolvedModels.entrySet()) {
            Identifier id = entry.getKey();
            if (id.equals(MissingCuboidModel.LOCATION)) continue;
            ResolvedModel model = entry.getValue();
            if (!(model.wrapped() instanceof CuboidModel cuboid)) continue;
            if (!(cuboid.geometry() instanceof UnbakedCuboidGeometry geom)) continue;
            List<CuboidModelElement> elements = geom.elements();
            if (elements.isEmpty()) continue;

            String groupKey = geometryGroupKey(id, scope);
            for (int i = 0; i < elements.size(); i++) {
                groups.computeIfAbsent(groupKey, k -> new ArrayList<>()).add(new ElementSlot(elements, i));
            }
        }

        for (var group : groups.entrySet()) {
            var slots = group.getValue();
            if (slots.size() < 2) continue;

            RandomSource random = SeedManager.getForked(
                Identifier.fromNamespaceAndPath(RandomSounds.MOD_ID, "geometry_shuffle_" + group.getKey()),
                RandomizerType.BLOCK_MODELS);

            Map<String, List<ElementSlot>> bySignature = new LinkedHashMap<>();
            for (ElementSlot slot : slots) {
                CuboidModelElement el = slot.list().get(slot.index());
                bySignature.computeIfAbsent(axisSignature(el), k -> new ArrayList<>()).add(slot);
            }

            for (var sigGroup : bySignature.entrySet()) {
                var sub = sigGroup.getValue();
                if (sub.size() < 2) continue;

                List<Vector3fc> froms = new ArrayList<>(sub.size());
                List<Vector3fc> tos = new ArrayList<>(sub.size());
                for (ElementSlot slot : sub) {
                    CuboidModelElement el = slot.list().get(slot.index());
                    froms.add(el.from());
                    tos.add(el.to());
                }

                int m = sub.size();
                int[] perm = new int[m];
                for (int i = 0; i < m; i++) perm[i] = i;
                for (int i = m - 1; i > 0; i--) {
                    int j = random.nextInt(i + 1);
                    int t = perm[i]; perm[i] = perm[j]; perm[j] = t;
                }

                for (int i = 0; i < m; i++) {
                    ElementSlot slot = sub.get(i);
                    CuboidModelElement el = slot.list().get(slot.index());
                    CuboidModelElement replacement = new CuboidModelElement(
                        froms.get(perm[i]), tos.get(perm[i]), el.faces(), el.rotation(), el.shadeDirectionOverride(), el.lightEmission());
                    slot.list().set(slot.index(), replacement);
                }
            }
        }
    }

    private static String axisSignature(CuboidModelElement el) {
        Vector3fc from = el.from();
        Vector3fc to = el.to();
        return (from.x() != to.x() ? "x" : "") + (from.y() != to.y() ? "y" : "") + (from.z() != to.z() ? "z" : "");
    }

    private static String geometryGroupKey(Identifier id, ShuffleScope scope) {
        if (scope == ShuffleScope.PER_NAMESPACE) {
            return id.getNamespace();
        } else if (scope == ShuffleScope.PER_CATEGORY) {
            String path = id.getPath();
            return path.contains("/") ? path.substring(0, path.indexOf('/')) : "other";
        }
        return "global";
    }

    private static String groupKey(BlockState state, ShuffleScope scope) {
        if (scope == ShuffleScope.PER_NAMESPACE) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            return id == null ? "unknown" : id.getNamespace();
        }
        return "global";
    }
}
