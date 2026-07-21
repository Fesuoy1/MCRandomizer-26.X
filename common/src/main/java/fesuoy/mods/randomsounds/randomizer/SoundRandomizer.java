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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SoundRandomizer {
    private static Map<Identifier, List<Weighted<Sound>>> originalSounds = null;

    @SuppressWarnings("unchecked")
    public static void shuffle(SoundManager soundManager) {
        ShuffleScope scope = SeedManager.getShuffleScope(RandomizerType.SOUNDS);
        if (scope == ShuffleScope.OFF) return;

        Map<Identifier, ?> registry = ((SoundManagerAccessor) soundManager).getRegistry();
        if (registry == null || registry.isEmpty()) return;

        saveBackup(registry);

        Map<String, List<Map.Entry<Identifier, ?>>> groups = new LinkedHashMap<>();
        for (var entry : registry.entrySet()) {
            groups.computeIfAbsent(groupKey(entry.getKey(), scope), k -> new ArrayList<>()).add(entry);
        }

        for (var groupEntries : groups.values()) {
            shuffleGroup(groupEntries, scope);
        }
    }

    public static void resetBackup() {
        originalSounds = null;
    }

    @SuppressWarnings("unchecked")
    public static void rehash(SoundManager soundManager) {
        ShuffleScope scope = SeedManager.getShuffleScope(RandomizerType.SOUNDS);
        Map<Identifier, ?> registry = ((SoundManagerAccessor) soundManager).getRegistry();
        if (registry == null || registry.isEmpty()) return;

        restoreBackup(registry);

        if (scope == ShuffleScope.OFF) {
            originalSounds = null;
            return;
        }

        saveBackup(registry);

        Map<String, List<Map.Entry<Identifier, ?>>> groups = new LinkedHashMap<>();
        for (var entry : registry.entrySet()) {
            groups.computeIfAbsent(groupKey(entry.getKey(), scope), k -> new ArrayList<>()).add(entry);
        }

        for (var groupEntries : groups.values()) {
            shuffleGroup(groupEntries, scope);
        }
    }

    @SuppressWarnings("unchecked")
    private static void saveBackup(Map<Identifier, ?> registry) {
        Map<Identifier, List<Weighted<Sound>>> backup = new HashMap<>();
        for (var entry : registry.entrySet()) {
            var accessor = (WeighedSoundEventsAccessor) (Object) entry.getValue();
            var list = accessor.getList();
            if (list != null) {
                backup.put(entry.getKey(), new ArrayList<>(list));
            }
        }
        originalSounds = backup;
    }

    @SuppressWarnings("unchecked")
    private static void restoreBackup(Map<Identifier, ?> registry) {
        if (originalSounds == null) return;
        for (var entry : registry.entrySet()) {
            var originalList = originalSounds.get(entry.getKey());
            if (originalList == null) continue;
            var accessor = (WeighedSoundEventsAccessor) (Object) entry.getValue();
            var list = accessor.getList();
            if (list != null) {
                list.clear();
                list.addAll(originalList);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static void shuffleGroup(List<Map.Entry<Identifier, ?>> entries, ShuffleScope scope) {
        if (SeedManager.isSoundShuffleAcrossTypes()) {
            shuffleMixed(entries, scope);
        } else {
            shuffleSeparated(entries, scope);
        }
    }

    private static void shuffleMixed(List<Map.Entry<Identifier, ?>> entries, ShuffleScope scope) {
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

        internalShuffle(allSounds, random);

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

    @SuppressWarnings("unchecked")
    private static void shuffleSeparated(List<Map.Entry<Identifier, ?>> entries, ShuffleScope scope) {
        var allStreamed = new ArrayList<Weighted<Sound>>();
        var allNonStreamed = new ArrayList<Weighted<Sound>>();
        var streamedCounts = new ArrayList<Integer>();
        var nonStreamedCounts = new ArrayList<Integer>();

        for (var entry : entries) {
            var accessor = (WeighedSoundEventsAccessor) (Object) entry.getValue();
            var list = accessor.getList();
            int sc = 0, nsc = 0;
            if (list != null) {
                for (var weighted : list) {
                    boolean streamed;
                    if (weighted instanceof Sound s) {
                        streamed = s.shouldStream();
                    } else {
                        streamed = weighted.getSound(RandomSource.create(0)).shouldStream();
                    }
                    if (streamed) {
                        allStreamed.add(weighted);
                        sc++;
                    } else {
                        allNonStreamed.add(weighted);
                        nsc++;
                    }
                }
            }
            streamedCounts.add(sc);
            nonStreamedCounts.add(nsc);
        }

        Identifier salt = Identifier.fromNamespaceAndPath(RandomSounds.MOD_ID,
            "sound_shuffle_" + scope.name().toLowerCase());
        RandomSource random = SeedManager.getForked(salt, RandomizerType.SOUNDS);

        if (allStreamed.size() >= 2) {
            RandomSource streamedRandom = random.fork();
            internalShuffle(allStreamed, streamedRandom);
        }
        if (allNonStreamed.size() >= 2) {
            RandomSource nonStreamedRandom = random.fork();
            internalShuffle(allNonStreamed, nonStreamedRandom);
        }

        int si = 0, nsi = 0;
        for (int i = 0; i < entries.size(); i++) {
            int sc = streamedCounts.get(i);
            int nsc = nonStreamedCounts.get(i);
            if (sc == 0 && nsc == 0) continue;

            var accessor = (WeighedSoundEventsAccessor) (Object) entries.get(i).getValue();
            var list = accessor.getList();
            list.clear();
            for (int j = 0; j < sc; j++) {
                list.add(allStreamed.get(si++));
            }
            for (int j = 0; j < nsc; j++) {
                list.add(allNonStreamed.get(nsi++));
            }
        }
    }

    private static void internalShuffle(ArrayList<Weighted<Sound>> list, RandomSource random) {
        for (int i = list.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            var temp = list.get(i);
            list.set(i, list.get(j));
            list.set(j, temp);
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
