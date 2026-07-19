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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class TranslationRandomizer {
    private static volatile Map<String, String> shuffledTranslations = Map.of();

    private TranslationRandomizer() {
    }

    public static void clear() {
        shuffledTranslations = Map.of();
    }

    public static void reload() {
        ShuffleScope scope = SeedManager.getShuffleScope(RandomizerType.TRANSLATIONS);
        if (scope == ShuffleScope.OFF) {
            clear();
            return;
        }

        Language language = Language.getInstance();
        if (!(language instanceof ClientLanguage clientLanguage)) {
            clear();
            return;
        }

        Map<String, String> storage = ((ClientLanguageAccessor) clientLanguage).getStorage();
        if (storage == null || storage.size() < 2) {
            clear();
            return;
        }

        Map<String, List<Map.Entry<String, String>>> groups = new LinkedHashMap<>();
        storage.entrySet().stream()
            .filter(e -> !e.getKey().startsWith(RandomSounds.MOD_ID + "."))
            .sorted(Map.Entry.comparingByKey())
            .forEach(entry -> groups.computeIfAbsent(
                groupKey(entry.getKey(), scope, entry.getValue()), ignored -> new ArrayList<>()).add(entry));

        Map<String, String> result = new LinkedHashMap<>();
        for (var group : groups.entrySet()) {
            shuffleGroup(group.getKey(), group.getValue(), result);
        }
        shuffledTranslations = Map.copyOf(result);
    }

    public static String getShuffled(String key, String original) {
        if (key.startsWith(RandomSounds.MOD_ID + ".")) return original;
        Map<String, String> translations = shuffledTranslations;
        if (translations.isEmpty() && SeedManager.shouldRandomize(RandomizerType.TRANSLATIONS)) {
            reload();
            translations = shuffledTranslations;
        }
        return translations.getOrDefault(key, original);
    }

    private static void shuffleGroup(String groupKey, List<Map.Entry<String, String>> entries, Map<String, String> result) {
        var values = new ArrayList<String>(entries.stream().map(Map.Entry::getValue).toList());
        if (values.size() >= 2) {
            RandomSource random = SeedManager.getForked(
                Identifier.fromNamespaceAndPath(RandomSounds.MOD_ID, "translation_" + groupKey.toLowerCase()),
                RandomizerType.TRANSLATIONS);
            for (int i = values.size() - 1; i > 0; i--) {
                int j = random.nextInt(i + 1);
                String value = values.get(i);
                values.set(i, values.get(j));
                values.set(j, value);
            }
        }

        for (int i = 0; i < entries.size(); i++) {
            result.put(entries.get(i).getKey(), values.get(i));
        }
    }

    private static String groupKey(String key, ShuffleScope scope, String value) {
        String scopePart;
        if (scope == ShuffleScope.PER_NAMESPACE) {
            int categoryEnd = key.indexOf('.');
            int namespaceEnd = categoryEnd < 0 ? -1 : key.indexOf('.', categoryEnd + 1);
            scopePart = namespaceEnd >= 0
                ? key.substring(categoryEnd + 1, namespaceEnd)
                : categoryEnd >= 0 ? key.substring(0, categoryEnd) : key;
        } else {
            scopePart = "global";
        }
        return scopePart + "_" + formatArgCount(value);
    }

    static int formatArgCount(String value) {
        int count = 0;
        for (int i = 0; i < value.length(); i++) {
            if (value.charAt(i) == '%') {
                if (i + 1 < value.length() && value.charAt(i + 1) == '%') {
                    i++;
                } else {
                    count++;
                }
            }
        }
        return count;
    }
}
