package fesuoy.mods.randomsounds.randomizer;

import fesuoy.mods.randomsounds.config.ShuffleScope;
import fesuoy.mods.randomsounds.mixin.ModelManagerAccessor;
import fesuoy.mods.randomsounds.RandomSounds;
import fesuoy.mods.randomsounds.randomizer.SeedManager.RandomizerType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ItemModelRandomizer {
    private static Map<Identifier, ItemModel> originalModels = null;

    public static void shuffle() {
        if (!SeedManager.shouldRandomize(RandomizerType.ITEM_MODELS)) return;

        ShuffleScope scope = SeedManager.getShuffleScope(RandomizerType.ITEM_MODELS);

        var modelManager = Minecraft.getInstance().getModelManager();
        var accessor = (ModelManagerAccessor) modelManager;
        Map<Identifier, ItemModel> itemModels = accessor.getBakedItemStackModels();
        if (itemModels == null || itemModels.size() < 2) return;

        originalModels = new HashMap<>(itemModels);

        Map<String, List<Map.Entry<Identifier, ItemModel>>> groups = new LinkedHashMap<>();
        for (var entry : itemModels.entrySet()) {
            groups.computeIfAbsent(groupKey(entry.getKey(), scope), k -> new ArrayList<>()).add(entry);
        }

        Map<Identifier, ItemModel> newMap = new HashMap<>();
        for (var group : groups.entrySet()) {
            shuffleGroup(group.getKey(), group.getValue(), newMap);
        }
        accessor.setBakedItemStackModels(newMap);
    }

    public static void resetBackup() {
        originalModels = null;
    }

    public static void rehash() {
        ShuffleScope scope = SeedManager.getShuffleScope(RandomizerType.ITEM_MODELS);

        var modelManager = Minecraft.getInstance().getModelManager();
        var accessor = (ModelManagerAccessor) modelManager;

        if (scope == ShuffleScope.OFF) {
            if (originalModels != null) {
                accessor.setBakedItemStackModels(new HashMap<>(originalModels));
                originalModels = null;
            }
            return;
        }

        if (originalModels != null) {
            accessor.setBakedItemStackModels(new HashMap<>(originalModels));
        }

        Map<Identifier, ItemModel> itemModels = accessor.getBakedItemStackModels();
        if (itemModels == null || itemModels.size() < 2) return;

        originalModels = new HashMap<>(itemModels);

        Map<String, List<Map.Entry<Identifier, ItemModel>>> groups = new LinkedHashMap<>();
        for (var entry : itemModels.entrySet()) {
            groups.computeIfAbsent(groupKey(entry.getKey(), scope), k -> new ArrayList<>()).add(entry);
        }

        Map<Identifier, ItemModel> newMap = new HashMap<>();
        for (var group : groups.entrySet()) {
            shuffleGroup(group.getKey(), group.getValue(), newMap);
        }
        accessor.setBakedItemStackModels(newMap);
    }

    private static void shuffleGroup(String groupKey, List<Map.Entry<Identifier, ItemModel>> group, Map<Identifier, ItemModel> out) {
        var models = new ArrayList<ItemModel>(group.size());
        for (var entry : group) models.add(entry.getValue());

        if (models.size() >= 2) {
            RandomSource random = SeedManager.getForked(
                Identifier.fromNamespaceAndPath(RandomSounds.MOD_ID, "item_model_shuffle_" + groupKey), RandomizerType.ITEM_MODELS);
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

    private static String groupKey(Identifier id, ShuffleScope scope) {
        return scope == ShuffleScope.PER_NAMESPACE ? id.getNamespace() : "global";
    }
}
