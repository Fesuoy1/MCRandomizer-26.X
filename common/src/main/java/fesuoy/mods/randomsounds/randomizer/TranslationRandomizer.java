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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TranslationRandomizer {
    private static Map<String, String> originalStorage = null;

    private TranslationRandomizer() {
    }

    public static void reload() {
        Language language = Language.getInstance();
        if (!(language instanceof ClientLanguage clientLanguage)) return;

        ShuffleScope scope = SeedManager.getShuffleScope(RandomizerType.TRANSLATIONS);

        Map<String, String> storage = new HashMap<>(((ClientLanguageAccessor) clientLanguage).getStorage());
        if (storage.size() < 2) return;

        if (scope == ShuffleScope.OFF) {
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

        if (scope == ShuffleScope.OFF) {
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
                groupKey(entry.getKey(), scope, entry.getValue()), ignored -> new ArrayList<>()).add(entry));

        Map<String, String> result = new LinkedHashMap<>(source.size());
        for (var group : groups.entrySet()) {
            shuffleGroup(group.getKey(), group.getValue(), result);
        }
        return result;
    }

    private static void shuffleGroup(String groupKey, List<Map.Entry<String, String>> entries, Map<String, String> result) {
        if (entries.size() < 2) {
            for (var entry : entries) {
                result.put(entry.getKey(), entry.getValue());
            }
            return;
        }

        List<TranslationSegments> allSegments = new ArrayList<>();
        for (var entry : entries) {
            allSegments.add(parseTranslation(entry.getValue()));
        }

        shuffleTextSegments(allSegments);

        for (int i = 0; i < entries.size(); i++) {
            result.put(entries.get(i).getKey(), rebuildTranslation(allSegments.get(i)));
        }
    }

    private static record TranslationSegments(List<String> formatSpecifiers, List<String> textSegments) {}

    private static TranslationSegments parseTranslation(String value) {
        List<String> formatSpecifiers = new ArrayList<>();
        List<String> textSegments = new ArrayList<>();

        Matcher m = FORMAT_SPECIFIER.matcher(value);
        int lastEnd = 0;
        while (m.find()) {
            textSegments.add(value.substring(lastEnd, m.start()));
            formatSpecifiers.add(value.substring(m.start(), m.end()));
            lastEnd = m.end();
        }
        textSegments.add(value.substring(lastEnd));

        return new TranslationSegments(formatSpecifiers, textSegments);
    }

    private static void shuffleTextSegments(List<TranslationSegments> allSegments) {
        Map<String, List<Integer>> groupsByFormat = new LinkedHashMap<>();
        for (int i = 0; i < allSegments.size(); i++) {
            String key = allSegments.get(i).formatSpecifiers.toString();
            groupsByFormat.computeIfAbsent(key, k -> new ArrayList<>()).add(i);
        }

        RandomSource random = SeedManager.getForked(
            Identifier.fromNamespaceAndPath(RandomSounds.MOD_ID, "translation_shuffle"),
            RandomizerType.TRANSLATIONS);

        for (var group : groupsByFormat.values()) {
            if (group.size() < 2) continue;

            int numSegments = allSegments.get(group.get(0)).textSegments.size();
            List<List<String>> segmentPools = new ArrayList<>(numSegments);
            for (int s = 0; s < numSegments; s++) {
                segmentPools.add(new ArrayList<>());
            }

            for (int idx : group) {
                var segs = allSegments.get(idx).textSegments;
                for (int s = 0; s < numSegments && s < segs.size(); s++) {
                    segmentPools.get(s).add(segs.get(s));
                }
            }

            for (List<String> pool : segmentPools) {
                if (pool.size() >= 2) {
                    for (int i = pool.size() - 1; i > 0; i--) {
                        int j = random.nextInt(i + 1);
                        String tmp = pool.get(i);
                        pool.set(i, pool.get(j));
                        pool.set(j, tmp);
                    }
                }
            }

            for (int gi = 0; gi < group.size(); gi++) {
                int idx = group.get(gi);
                var newSegments = new ArrayList<String>(numSegments);
                for (int s = 0; s < numSegments; s++) {
                    newSegments.add(segmentPools.get(s).get(gi % segmentPools.get(s).size()));
                }
                allSegments.set(idx, new TranslationSegments(allSegments.get(idx).formatSpecifiers, newSegments));
            }
        }
    }

    private static String rebuildTranslation(TranslationSegments segments) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < segments.textSegments.size(); i++) {
            sb.append(segments.textSegments.get(i));
            if (i < segments.formatSpecifiers.size()) {
                sb.append(segments.formatSpecifiers.get(i));
            }
        }
        return sb.toString();
    }

    private static String groupKey(String key, ShuffleScope scope, String value) {
        String scopePart;
        if (scope == ShuffleScope.PER_NAMESPACE) {
            int firstDot = key.indexOf('.');
            scopePart = firstDot >= 0 ? key.substring(0, firstDot) : key;
        } else if (scope == ShuffleScope.PER_CATEGORY) {
            int firstDot = key.indexOf('.');
            if (firstDot >= 0) {
                int secondDot = key.indexOf('.', firstDot + 1);
                scopePart = secondDot >= 0 ? key.substring(firstDot + 1, secondDot) : key.substring(firstDot + 1);
            } else {
                scopePart = key;
            }
        } else {
            scopePart = "global";
        }
        return scopePart + "_" + formatSignature(value);
    }

    private static final Pattern FORMAT_SPECIFIER = Pattern.compile("%(?:\\d+\\$)?[\\-#+ 0,(]*\\d*(?:\\.\\d*)?[bBhHsScCdDeEfFgGaAxtT%]");

    static String formatSignature(String value) {
        StringBuilder sb = new StringBuilder();
        Matcher m = FORMAT_SPECIFIER.matcher(value);
        while (m.find()) {
            char c = value.charAt(m.end() - 1);
            if (c != '%') sb.append(c);
        }
        return sb.toString();
    }
}
