package fesuoy.mods.randomsounds.randomizer;

import fesuoy.mods.randomsounds.RandomSounds;
import fesuoy.mods.randomsounds.config.ShuffleScope;
import fesuoy.mods.randomsounds.randomizer.SeedManager.RandomizerType;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.locale.Language;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class TranslationRandomizer {
    private static Map<String, String> originalStorage = null;
    private static Field storageField;
    private static Field rtlField;
    private static Constructor<ClientLanguage> clientLanguageCtor;

    static {
        try {
            // TODO: use accessors instead of reflections
            storageField = ClientLanguage.class.getDeclaredField("storage");
            storageField.setAccessible(true);
            rtlField = ClientLanguage.class.getDeclaredField("defaultRightToLeft");
            rtlField.setAccessible(true);
            clientLanguageCtor = ClientLanguage.class.getDeclaredConstructor(Map.class, boolean.class);
            clientLanguageCtor.setAccessible(true);
        } catch (Exception e) {
            RandomSounds.LOGGER.error("Failed to access ClientLanguage internals", e);
        }
    }

    private TranslationRandomizer() {
    }

    @SuppressWarnings("unchecked")
    public static void reload() {
        if (storageField == null) return;

        Language language = Language.getInstance();
        if (!(language instanceof ClientLanguage clientLanguage)) return;

        ShuffleScope scope = SeedManager.getShuffleScope(RandomizerType.TRANSLATIONS);

        Map<String, String> storage;
        try {
            storage = new HashMap<>((Map<String, String>) storageField.get(clientLanguage));
        } catch (Exception e) {
            RandomSounds.LOGGER.error("Failed to read ClientLanguage.storage", e);
            return;
        }
        if (storage.size() < 2) return;

        if (scope == ShuffleScope.OFF) {
            return;
        }

        originalStorage = new HashMap<>(storage);
        injectShuffledLanguage(storage, scope, clientLanguage);
    }

    @SuppressWarnings("unchecked")
    public static void rehash() {
        if (storageField == null) return;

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
            try {
                baseStorage = new HashMap<>((Map<String, String>) storageField.get(clientLanguage));
            } catch (Exception e) {
                RandomSounds.LOGGER.error("Failed to read ClientLanguage.storage for rehash", e);
                return;
            }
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
        boolean rtl;
        try {
            rtl = rtlField.getBoolean(current);
        } catch (Exception e) {
            rtl = false;
        }
        try {
            ClientLanguage newLanguage = clientLanguageCtor.newInstance(Map.copyOf(data), rtl);
            Language.inject(newLanguage);
        } catch (Exception e) {
            RandomSounds.LOGGER.error("Failed to inject shuffled Language", e);
        }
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
