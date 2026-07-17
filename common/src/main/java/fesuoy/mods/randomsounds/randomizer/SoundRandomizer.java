package fesuoy.mods.randomsounds.randomizer;

import fesuoy.mods.randomsounds.config.ShuffleScope;
import fesuoy.mods.randomsounds.mixin.SoundManagerAccessor;
import fesuoy.mods.randomsounds.mixin.WeighedSoundEventsAccessor;
import fesuoy.mods.randomsounds.RandomSounds;
import fesuoy.mods.randomsounds.randomizer.SeedManager.RandomizerType;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.Weighted;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SoundRandomizer {
    @SuppressWarnings("unchecked")
    public static void shuffle(SoundManager soundManager) {
        ShuffleScope scope = SeedManager.getShuffleScope(RandomizerType.SOUNDS);
        if (scope == ShuffleScope.OFF) return;

        Map<Identifier, ?> registry = ((SoundManagerAccessor) soundManager).getRegistry();
        if (registry == null || registry.isEmpty()) return;

        Map<String, List<Map.Entry<Identifier, ?>>> groups = new LinkedHashMap<>();
        for (var entry : registry.entrySet()) {
            groups.computeIfAbsent(groupKey(entry.getKey(), scope), k -> new ArrayList<>()).add(entry);
        }

        for (var groupEntries : groups.values()) {
            shuffleGroup(groupEntries, scope);
        }
    }

    @SuppressWarnings("unchecked")
    private static void shuffleGroup(List<Map.Entry<Identifier, ?>> entries, ShuffleScope scope) {
        var allSounds = new ArrayList<Weighted<Sound>>();
        var counts = new ArrayList<Integer>();

        for (var entry : entries) {
            var accessor = (WeighedSoundEventsAccessor) (Object) entry.getValue();
            var list = accessor.getList();
            if (list != null && !list.isEmpty()) {
                counts.add(list.size());
                allSounds.addAll(list);
            } else {
                counts.add(0);
            }
        }

        if (allSounds.size() < 2) return;

        Identifier salt = Identifier.fromNamespaceAndPath(RandomSounds.MOD_ID,
            "sound_shuffle_" + scope.name().toLowerCase());
        RandomSource random = SeedManager.getForked(salt, RandomizerType.SOUNDS);

        for (int i = allSounds.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            var temp = allSounds.get(i);
            allSounds.set(i, allSounds.get(j));
            allSounds.set(j, temp);
        }

        int idx = 0;
        for (int i = 0; i < entries.size(); i++) {
            int count = counts.get(i);
            if (count == 0) continue;

            var accessor = (WeighedSoundEventsAccessor) (Object) entries.get(i).getValue();
            var list = accessor.getList();
            list.clear();
            for (int j = 0; j < count; j++) {
                list.add(allSounds.get(idx++));
            }
        }
    }

    private static String groupKey(Identifier id, ShuffleScope scope) {
        return switch (scope) {
            case PER_NAMESPACE -> id.getNamespace();
            case PER_CATEGORY -> {
                String path = id.getPath();
                int dot = path.indexOf('.');
                yield dot >= 0 ? path.substring(0, dot) : path;
            }
            default -> "global";
        };
    }
}
