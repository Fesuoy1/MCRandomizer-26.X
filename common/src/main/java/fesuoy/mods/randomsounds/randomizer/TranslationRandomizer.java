package fesuoy.mods.randomsounds.randomizer;

import fesuoy.mods.randomsounds.RandomSounds;
import fesuoy.mods.randomsounds.config.ShuffleScope;
import fesuoy.mods.randomsounds.mixin.ClientLanguageAccessor;
import fesuoy.mods.randomsounds.randomizer.SeedManager.RandomizerType;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.locale.Language;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class TranslationRandomizer {
    private static Map<String, String> originalStorage = null;

    private static final record FormatSpec(int index, boolean positional, char conversion) {}

    private TranslationRandomizer() {
    }

    public static void reload() {
        Language language = Language.getInstance();
        if (!(language instanceof ClientLanguage clientLanguage)) return;

        ShuffleScope scope = SeedManager.getShuffleScope(RandomizerType.TRANSLATIONS);

        Map<String, String> storage = new HashMap<>(((ClientLanguageAccessor) clientLanguage).getStorage());
        if (storage.size() < 2) return;

        if (!SeedManager.shouldRandomize(RandomizerType.TRANSLATIONS)) {
            return;
        }

        if (originalStorage == null) {
            originalStorage = new HashMap<>(storage);
        }
        injectShuffledLanguage(storage, scope, clientLanguage);
    }

    public static void rehash() {
        Language language = Language.getInstance();
        if (!(language instanceof ClientLanguage clientLanguage)) return;

        ShuffleScope scope = SeedManager.getShuffleScope(RandomizerType.TRANSLATIONS);

        if (!SeedManager.shouldRandomize(RandomizerType.TRANSLATIONS)) {
            if (originalStorage != null) {
                injectLanguage(originalStorage, clientLanguage);
                originalStorage = null;
            }
            return;
        }

        Map<String, String> baseStorage = originalStorage;
        if (baseStorage == null) {
            baseStorage = new HashMap<>(((ClientLanguageAccessor) clientLanguage).getStorage());
            if (baseStorage.size() < 2) return;
            originalStorage = new HashMap<>(baseStorage);
        }

        injectShuffledLanguage(baseStorage, scope, clientLanguage);
    }

    private static void injectShuffledLanguage(Map<String, String> source, ShuffleScope scope, ClientLanguage current) {
        Map<String, String> shuffled = buildShuffled(source, scope);
        injectLanguage(shuffled, current);
    }

    private static void injectLanguage(Map<String, String> data, ClientLanguage current) {
        boolean rtl = ((ClientLanguageAccessor) current).getDefaultRightToLeft();
        ClientLanguage newLanguage = ClientLanguageAccessor.invokeConstructor(Map.copyOf(data), rtl);
        Language.inject(newLanguage);
    }

    private static Map<String, String> buildShuffled(Map<String, String> source, ShuffleScope scope) {
        Map<String, List<Map.Entry<String, String>>> groups = new LinkedHashMap<>();
        source.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .forEach(entry -> groups.computeIfAbsent(
                groupKey(entry.getKey(), scope), ignored -> new ArrayList<>()).add(entry));

        Map<String, String> result = new LinkedHashMap<>(source.size());
        for (var group : groups.entrySet()) {
            shuffleGroup(group.getValue(), result);
        }
        return result;
    }

    private static void shuffleGroup(List<Map.Entry<String, String>> entries, Map<String, String> result) {
        int n = entries.size();
        if (n < 2) {
            for (var entry : entries) {
                result.put(entry.getKey(), entry.getValue());
            }
            return;
        }

        int[] argCounts = new int[n];
        Map<Integer, List<Integer>> buckets = new HashMap<>();
        for (int i = 0; i < n; i++) {
            argCounts[i] = requiredArgs(entries.get(i).getValue());
            buckets.computeIfAbsent(argCounts[i], k -> new ArrayList<>()).add(i);
        }

        RandomSource random = SeedManager.getForked(
            Identifier.fromNamespaceAndPath(RandomSounds.MOD_ID, "translation_shuffle"),
            RandomizerType.TRANSLATIONS);

        for (var bucket : buckets.values()) {
            int size = bucket.size();
            if (size < 2) {
                result.put(entries.get(bucket.get(0)).getKey(), entries.get(bucket.get(0)).getValue());
                continue;
            }

            List<String> bucketValues = new ArrayList<>(size);
            for (int idx : bucket) bucketValues.add(entries.get(idx).getValue());
            int offset = 1 + random.nextInt(size - 1);
            for (int j = 0; j < size; j++) {
                result.put(entries.get(bucket.get(j)).getKey(), bucketValues.get((j + offset) % size));
            }
        }
    }

    private static int requiredArgs(String value) {
        List<FormatSpec> specs = parseTranslation(value);
        int max = 0;
        int seq = 0;
        for (FormatSpec spec : specs) {
            seq++;
            int idx = spec.positional() ? spec.index() : seq;
            if (idx > max) max = idx;
        }
        return max;
    }

    private static List<FormatSpec> parseTranslation(String value) {
        List<FormatSpec> specs = new ArrayList<>();

        int i = 0;
        while (i < value.length()) {
            char c = value.charAt(i);
            if (c == '%' && i + 1 < value.length()) {
                char next = value.charAt(i + 1);
                if (next == '%' || next == 'n') {
                    i += 2;
                    continue;
                }
                i++;

                boolean positional = false;
                int index = -1;

                int numStart = i;
                while (i < value.length() && Character.isDigit(value.charAt(i))) i++;
                if (i > numStart && i < value.length() && value.charAt(i) == '$') {
                    positional = true;
                    index = Integer.parseInt(value.substring(numStart, i));
                    i++;
                }

                while (i < value.length() && isFormatFlag(value.charAt(i))) i++;
                while (i < value.length() && Character.isDigit(value.charAt(i))) i++;
                if (i < value.length() && value.charAt(i) == '.') {
                    i++;
                    while (i < value.length() && Character.isDigit(value.charAt(i))) i++;
                }

                if (i < value.length()) {
                    char conv = value.charAt(i);
                    i++;
                    specs.add(new FormatSpec(index, positional, conv));
                }
            } else {
                i++;
            }
        }

        return specs;
    }

    private static boolean isFormatFlag(char c) {
        return c == '-' || c == '#' || c == '+' || c == ' ' || c == '0' || c == ',' || c == '(';
    }

    private static String groupKey(String key, ShuffleScope scope) {
        if (scope == ShuffleScope.PER_NAMESPACE) {
            int firstDot = key.indexOf('.');
            return firstDot >= 0 ? key.substring(0, firstDot) : key;
        } else if (scope == ShuffleScope.PER_CATEGORY) {
            int firstDot = key.indexOf('.');
            if (firstDot >= 0) {
                int secondDot = key.indexOf('.', firstDot + 1);
                return secondDot >= 0 ? key.substring(firstDot + 1, secondDot) : key.substring(firstDot + 1);
            } else {
                return key;
            }
        } else {
            return "global";
        }
    }
}
