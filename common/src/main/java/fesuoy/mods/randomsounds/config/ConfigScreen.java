package fesuoy.mods.randomsounds.config;

import fesuoy.mods.randomsounds.RandomSounds;
import fesuoy.mods.randomsounds.randomizer.SeedManager;
import fesuoy.mods.randomsounds.randomizer.SeedManager.RandomizerType;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.levelgen.RandomSupport;

import java.util.EnumSet;
import java.util.Set;
import java.util.function.Consumer;

public class ConfigScreen extends Screen {
    private static final ShuffleScope[] SOUND_SCOPES = {ShuffleScope.GLOBAL, ShuffleScope.PER_CATEGORY, ShuffleScope.PER_NAMESPACE};
    private static final ShuffleScope[] TEXTURE_SCOPES = {ShuffleScope.GLOBAL, ShuffleScope.PER_CATEGORY, ShuffleScope.PER_NAMESPACE, ShuffleScope.EVERYTHING};
    private static final ShuffleScope[] BLOCK_MODEL_SCOPES = {ShuffleScope.GLOBAL, ShuffleScope.PER_NAMESPACE};
    private static final ShuffleScope[] ITEM_MODEL_SCOPES = {ShuffleScope.GLOBAL, ShuffleScope.PER_NAMESPACE};
    private static final ShuffleScope[] TRANSLATION_SCOPES = {ShuffleScope.GLOBAL, ShuffleScope.PER_NAMESPACE};
    private static final AtlasScope[] ATLAS_SCOPES = {AtlasScope.BLOCKS, AtlasScope.ITEMS, AtlasScope.PARTICLES, AtlasScope.ALL, AtlasScope.EVERYTHING};

    private static final String SCOPE_PREFIX = "fesuoy_randomizer.config.scope.";
    private static final String ATLAS_PREFIX = "fesuoy_randomizer.config.atlas_scope.";

    private final Screen parent;
    private ModConfig initialConfig;
    private GridLayout layout;
    private ScrollableLayout bodyScroll;
    private int colWidth;

    private long soundSeed;
    private long textureSeed;
    private long modelSeed;
    private long translationSeed;
    private boolean soundEnabled;
    private ShuffleScope soundScope;
    private boolean atlasEnabled;
    private AtlasScope atlasScope;
    private boolean textureEnabled;
    private ShuffleScope textureScope;
    private boolean blockModelEnabled;
    private ShuffleScope blockModelScope;
    private boolean itemModelEnabled;
    private ShuffleScope itemModelScope;
    private boolean translationEnabled;
    private ShuffleScope translationScope;
    private boolean atlasShuffleSameSizeOnly;
    private boolean soundShuffleAcrossTypes;

    public ConfigScreen(Screen parent) {
        super(text("fesuoy_randomizer.config.title"));
        this.parent = parent;
        this.initialConfig = ConfigStore.load();
        this.soundSeed = initialConfig.soundSeed;
        this.textureSeed = initialConfig.textureSeed;
        this.modelSeed = initialConfig.modelSeed;
        this.translationSeed = initialConfig.translationSeed;
        this.soundEnabled = initialConfig.soundEnabled;
        this.soundScope = initialConfig.soundScope == ShuffleScope.OFF ? ShuffleScope.GLOBAL : initialConfig.soundScope;
        this.atlasEnabled = initialConfig.atlasEnabled;
        this.atlasScope = initialConfig.atlasScope == AtlasScope.OFF ? AtlasScope.ALL : initialConfig.atlasScope;
        this.textureEnabled = initialConfig.textureEnabled;
        this.textureScope = initialConfig.textureScope == ShuffleScope.OFF ? ShuffleScope.GLOBAL : initialConfig.textureScope;
        this.blockModelEnabled = initialConfig.blockModelEnabled;
        this.blockModelScope = initialConfig.blockModelScope == ShuffleScope.OFF ? ShuffleScope.GLOBAL : initialConfig.blockModelScope;
        this.itemModelEnabled = initialConfig.itemModelEnabled;
        this.itemModelScope = initialConfig.itemModelScope == ShuffleScope.OFF ? ShuffleScope.GLOBAL : initialConfig.itemModelScope;
        this.translationEnabled = initialConfig.translationEnabled;
        this.translationScope = initialConfig.translationScope == ShuffleScope.OFF ? ShuffleScope.GLOBAL : initialConfig.translationScope;
        this.atlasShuffleSameSizeOnly = initialConfig.atlasShuffleSameSizeOnly;
        this.soundShuffleAcrossTypes = initialConfig.soundShuffleAcrossTypes;
    }

    @Override
    protected void init() {
        int availableWidth = this.width - 32;
        this.colWidth = (availableWidth - 10) / 2;

        this.layout = new GridLayout().columnSpacing(10).rowSpacing(6);
        layout.defaultCellSetting().alignHorizontallyCenter();
        var grid = layout.createRowHelper(2);

        LinearLayout leftColumn = LinearLayout.vertical().spacing(8);
        leftColumn.addChild(buildSoundsSection());
        leftColumn.addChild(buildModelsSection());

        LinearLayout rightColumn = LinearLayout.vertical().spacing(8);
        rightColumn.addChild(buildTexturesSection());
        rightColumn.addChild(buildTranslationsSection());

        grid.addChild(leftColumn);
        grid.addChild(rightColumn);

        int halfBtn = (colWidth * 2 + 10 - 4) / 2;

        grid.addChild(Button.builder(
                Component.literal("Save & Close"),
                btn -> {
                    if (isDirty()) {
                        save();
                        Set<RandomizerType> changed = computeChangedDomains();
                        applyChanges(changed);
                    }
                    this.minecraft.gui.setScreen(parent);
                }
        ).width(colWidth * 2 + 10).tooltip(Tooltip.create(Component.literal("Save changes, apply, and close"))).build(), 2);

        grid.addChild(Button.builder(
                Component.literal("Apply & Reload"),
                btn -> {
                    save();
                    Set<RandomizerType> changed = computeChangedDomains();
                    applyChanges(changed);
                    updateInitialConfig();
                }
        ).width(halfBtn).tooltip(Tooltip.create(Component.literal("Save changes and apply immediately"))).build());

        grid.addChild(Button.builder(
                net.minecraft.network.chat.CommonComponents.GUI_CANCEL,
                btn -> this.minecraft.gui.setScreen(parent)
        ).width(halfBtn).tooltip(Tooltip.create(Component.literal("Discard changes and close"))).build());

        layout.arrangeElements();
        int contentWidth = layout.getWidth();

        this.bodyScroll = new ScrollableLayout(
                this.minecraft, layout, this.height - 20
        );
        this.bodyScroll.arrangeElements();
        this.bodyScroll.setPosition((this.width - contentWidth) / 2, 10);
        this.bodyScroll.visitWidgets(this::addRenderableWidget);
    }

    private LinearLayout buildSoundsSection() {
        LinearLayout s = LinearLayout.vertical().spacing(4);
        s.addChild(sectionHeader("fesuoy_randomizer.config.sounds_header"));
        s.addChild(checkbox("fesuoy_randomizer.config.sound_enabled",
                "fesuoy_randomizer.config.sound_enabled.tooltip", soundEnabled, v -> soundEnabled = v));
        s.addChild(checkbox("fesuoy_randomizer.config.sound_shuffle_across_types",
                "fesuoy_randomizer.config.sound_shuffle_across_types.tooltip", soundShuffleAcrossTypes, v -> soundShuffleAcrossTypes = v));
        s.addChild(scopeButton("Sound Shuffling", "Scope of sound shuffling",
                SCOPE_PREFIX, SOUND_SCOPES, soundScope, v -> soundScope = v));
        s.addChild(seedRow("Sound Seed", soundSeed, v -> soundSeed = v));
        return s;
    }

    private LinearLayout buildTexturesSection() {
        LinearLayout s = LinearLayout.vertical().spacing(4);
        s.addChild(sectionHeader("fesuoy_randomizer.config.textures_header"));
        s.addChild(checkbox("fesuoy_randomizer.config.atlas_enabled",
                "fesuoy_randomizer.config.atlas_enabled.tooltip", atlasEnabled, v -> atlasEnabled = v));
        s.addChild(checkbox("fesuoy_randomizer.config.atlas_shuffle_same_size_only",
                "fesuoy_randomizer.config.atlas_shuffle_same_size_only.tooltip", atlasShuffleSameSizeOnly, v -> atlasShuffleSameSizeOnly = v));
        s.addChild(scopeButton("Atlas Shuffling", "Which texture atlases to shuffle",
                ATLAS_PREFIX, ATLAS_SCOPES, atlasScope, v -> atlasScope = v));
        s.addChild(checkbox("fesuoy_randomizer.config.texture_enabled",
                "fesuoy_randomizer.config.texture_enabled.tooltip", textureEnabled, v -> textureEnabled = v));
        s.addChild(scopeButton("Texture Shuffling", "Scope of texture shuffling",
                SCOPE_PREFIX, TEXTURE_SCOPES, textureScope, v -> textureScope = v));
        s.addChild(seedRow("Texture Seed", textureSeed, v -> textureSeed = v));
        return s;
    }

    private LinearLayout buildModelsSection() {
        LinearLayout s = LinearLayout.vertical().spacing(4);
        s.addChild(sectionHeader("fesuoy_randomizer.config.models_header"));
        s.addChild(checkbox("fesuoy_randomizer.config.block_model_enabled",
                "fesuoy_randomizer.config.block_model_enabled.tooltip", blockModelEnabled, v -> blockModelEnabled = v));
        s.addChild(scopeButton("Block Models", "Scope of block model swapping",
                SCOPE_PREFIX, BLOCK_MODEL_SCOPES, blockModelScope, v -> blockModelScope = v));
        s.addChild(checkbox("fesuoy_randomizer.config.item_model_enabled",
                "fesuoy_randomizer.config.item_model_enabled.tooltip", itemModelEnabled, v -> itemModelEnabled = v));
        s.addChild(scopeButton("Item Models", "Scope of item model swapping",
                SCOPE_PREFIX, ITEM_MODEL_SCOPES, itemModelScope, v -> itemModelScope = v));
        s.addChild(seedRow("Model Seed", modelSeed, v -> modelSeed = v));
        return s;
    }

    private LinearLayout buildTranslationsSection() {
        LinearLayout s = LinearLayout.vertical().spacing(4);
        s.addChild(sectionHeader("fesuoy_randomizer.config.translations_header"));
        s.addChild(checkbox("fesuoy_randomizer.config.translation_enabled",
                "fesuoy_randomizer.config.translation_enabled.tooltip", translationEnabled, v -> translationEnabled = v));
        s.addChild(scopeButton("Text Shuffling", "Scope of text shuffling",
                SCOPE_PREFIX, TRANSLATION_SCOPES, translationScope, v -> translationScope = v));
        s.addChild(seedRow("Text Seed", translationSeed, v -> translationSeed = v));
        return s;
    }

    private StringWidget sectionHeader(String key) {
        return new StringWidget(colWidth, 12, Component.literal("\u00a7l").append(text(key)), this.font);
    }

    private Checkbox checkbox(String key, String tooltipKey, boolean selected, Consumer<Boolean> setter) {
        return Checkbox.builder(text(key), this.font)
            .pos(0, 0).maxWidth(colWidth).selected(selected)
            .onValueChange((btn, val) -> setter.accept(val))
            .tooltip(Tooltip.create(text(tooltipKey)))
            .build();
    }

    private <T extends Enum<T>> CycleButton<T> scopeButton(String name, String tooltipText, String valuePrefix, T[] values, T initialValue, Consumer<T> setter) {
        return CycleButton.<T>builder(
                value -> text(valuePrefix + value.name().toLowerCase()),
                () -> initialValue
            )
            .withValues(values)
            .withTooltip(value -> Tooltip.create(Component.literal(tooltipText)))
            .create(0, 0, colWidth, 20, text(name), (btn, val) -> setter.accept(val));
    }

    private LinearLayout seedRow(String labelKey, long seed, Consumer<Long> setter) {
        StringWidget label = new StringWidget(text(labelKey), this.font);
        int labelW = this.font.width(text(labelKey));
        int buttonW = 55;
        int editW = colWidth - labelW - buttonW - 12;
        if (editW < 40) editW = 40;
        var editBox = new EditBox(this.font, editW, 20, Component.empty());
        editBox.setValue(String.valueOf(seed));
        editBox.setResponder(s -> {
            try { setter.accept(Long.parseLong(s)); } catch (NumberFormatException ignored) {}
        });
        LinearLayout row = LinearLayout.horizontal().spacing(4);
        row.defaultCellSetting().alignVerticallyMiddle();
        row.addChild(label);
        row.addChild(editBox);
        row.addChild(Button.builder(text("fesuoy_randomizer.config.randomize"), b -> {
                long newSeed = RandomSupport.generateUniqueSeed();
                setter.accept(newSeed);
                editBox.setValue(String.valueOf(newSeed));
            })
            .size(buttonW, 20)
            .tooltip(Tooltip.create(Component.literal("Generate a new random seed")))
            .build());
        return row;
    }

    @Override
    protected void repositionElements() {
        this.clearWidgets();
        this.init();
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    private void save() {
        ModConfig cfg = new ModConfig();
        cfg.configVersion = 2;
        cfg.soundSeed = soundSeed;
        cfg.textureSeed = textureSeed;
        cfg.modelSeed = modelSeed;
        cfg.translationSeed = translationSeed;
        cfg.soundEnabled = soundEnabled;
        cfg.soundScope = soundScope;
        cfg.atlasEnabled = atlasEnabled;
        cfg.atlasScope = atlasScope;
        cfg.textureEnabled = textureEnabled;
        cfg.textureScope = textureScope;
        cfg.blockModelEnabled = blockModelEnabled;
        cfg.blockModelScope = blockModelScope;
        cfg.itemModelEnabled = itemModelEnabled;
        cfg.itemModelScope = itemModelScope;
        cfg.translationEnabled = translationEnabled;
        cfg.translationScope = translationScope;
        cfg.atlasShuffleSameSizeOnly = atlasShuffleSameSizeOnly;
        cfg.soundShuffleAcrossTypes = soundShuffleAcrossTypes;
        ConfigStore.save(cfg);
        SeedManager.init(cfg);
    }

    private Set<RandomizerType> computeChangedDomains() {
        Set<RandomizerType> changed = EnumSet.noneOf(RandomizerType.class);
        if (domainChanged(soundEnabled, soundScope, initialConfig.soundEnabled, initialConfig.soundScope,
            soundSeed, initialConfig.soundSeed, soundShuffleAcrossTypes != initialConfig.soundShuffleAcrossTypes))
            changed.add(RandomizerType.SOUNDS);
        if (domainChanged(atlasEnabled, atlasScope, initialConfig.atlasEnabled, initialConfig.atlasScope,
            textureSeed, initialConfig.textureSeed, atlasShuffleSameSizeOnly != initialConfig.atlasShuffleSameSizeOnly))
            changed.add(RandomizerType.ATLAS);
        if (domainChanged(textureEnabled, textureScope, initialConfig.textureEnabled, initialConfig.textureScope,
            textureSeed, initialConfig.textureSeed, false))
            changed.add(RandomizerType.TEXTURES);
        if (domainChanged(blockModelEnabled, blockModelScope, initialConfig.blockModelEnabled, initialConfig.blockModelScope,
            modelSeed, initialConfig.modelSeed, false))
            changed.add(RandomizerType.BLOCK_MODELS);
        if (domainChanged(itemModelEnabled, itemModelScope, initialConfig.itemModelEnabled, initialConfig.itemModelScope,
            modelSeed, initialConfig.modelSeed, false))
            changed.add(RandomizerType.ITEM_MODELS);
        if (domainChanged(translationEnabled, translationScope, initialConfig.translationEnabled, initialConfig.translationScope,
            translationSeed, initialConfig.translationSeed, false))
            changed.add(RandomizerType.TRANSLATIONS);
        return changed;
    }

    private static boolean domainChanged(boolean enabled, Enum<?> scope, boolean initEnabled, Enum<?> initScope,
        long seed, long initSeed, boolean flagChanged) {
        return enabled != initEnabled || seed != initSeed || flagChanged
            || (enabled && scope != initScope)
            || (enabled && seed == 0);
    }

    private void applyChanges(Set<RandomizerType> changed) {
        if (!changed.isEmpty()) RandomSounds.applyChanges(changed);
    }

    private boolean isDirty() {
        return domainDirty(soundEnabled, soundScope, initialConfig.soundEnabled, initialConfig.soundScope,
            soundSeed, initialConfig.soundSeed, soundShuffleAcrossTypes != initialConfig.soundShuffleAcrossTypes)
            || domainDirty(atlasEnabled, atlasScope, initialConfig.atlasEnabled, initialConfig.atlasScope,
            textureSeed, initialConfig.textureSeed, atlasShuffleSameSizeOnly != initialConfig.atlasShuffleSameSizeOnly)
            || domainDirty(textureEnabled, textureScope, initialConfig.textureEnabled, initialConfig.textureScope,
            textureSeed, initialConfig.textureSeed, false)
            || domainDirty(blockModelEnabled, blockModelScope, initialConfig.blockModelEnabled, initialConfig.blockModelScope,
            modelSeed, initialConfig.modelSeed, false)
            || domainDirty(itemModelEnabled, itemModelScope, initialConfig.itemModelEnabled, initialConfig.itemModelScope,
            modelSeed, initialConfig.modelSeed, false)
            || domainDirty(translationEnabled, translationScope, initialConfig.translationEnabled, initialConfig.translationScope,
            translationSeed, initialConfig.translationSeed, false);
    }

    private static boolean domainDirty(boolean enabled, Enum<?> scope, boolean initEnabled, Enum<?> initScope,
        long seed, long initSeed, boolean flagChanged) {
        return enabled != initEnabled || scope != initScope || seed != initSeed || flagChanged
            || (enabled && seed == 0);
    }

    private void updateInitialConfig() {
        initialConfig.soundSeed = soundSeed;
        initialConfig.textureSeed = textureSeed;
        initialConfig.modelSeed = modelSeed;
        initialConfig.translationSeed = translationSeed;
        initialConfig.soundEnabled = soundEnabled;
        initialConfig.soundScope = soundScope;
        initialConfig.atlasEnabled = atlasEnabled;
        initialConfig.atlasScope = atlasScope;
        initialConfig.textureEnabled = textureEnabled;
        initialConfig.textureScope = textureScope;
        initialConfig.blockModelEnabled = blockModelEnabled;
        initialConfig.blockModelScope = blockModelScope;
        initialConfig.itemModelEnabled = itemModelEnabled;
        initialConfig.itemModelScope = itemModelScope;
        initialConfig.translationEnabled = translationEnabled;
        initialConfig.translationScope = translationScope;
        initialConfig.atlasShuffleSameSizeOnly = atlasShuffleSameSizeOnly;
        initialConfig.soundShuffleAcrossTypes = soundShuffleAcrossTypes;
    }

    private static MutableComponent text(String key) {
        return Component.translatableWithFallback(key, fallback(key));
    }

    private static String fallback(String key) {
        return switch (key) {
            case "fesuoy_randomizer.config.title" -> "Randomizer Config";
            case "fesuoy_randomizer.config.sounds_header" -> "Sounds";
            case "fesuoy_randomizer.config.textures_header" -> "Textures";
            case "fesuoy_randomizer.config.models_header" -> "Models";
            case "fesuoy_randomizer.config.translations_header" -> "Translations";
            case "fesuoy_randomizer.config.sound_enabled" -> "Enable Sound Shuffling";
            case "fesuoy_randomizer.config.sound_enabled.tooltip" -> "Toggle sound shuffling on/off";
            case "fesuoy_randomizer.config.atlas_enabled" -> "Enable Atlas Shuffling";
            case "fesuoy_randomizer.config.atlas_enabled.tooltip" -> "Toggle atlas sprite shuffling on/off";
            case "fesuoy_randomizer.config.texture_enabled" -> "Enable Texture Shuffling";
            case "fesuoy_randomizer.config.texture_enabled.tooltip" -> "Toggle non-atlas texture shuffling on/off";
            case "fesuoy_randomizer.config.block_model_enabled" -> "Enable Block Model Shuffling";
            case "fesuoy_randomizer.config.block_model_enabled.tooltip" -> "Toggle block model shuffling on/off";
            case "fesuoy_randomizer.config.item_model_enabled" -> "Enable Item Model Shuffling";
            case "fesuoy_randomizer.config.item_model_enabled.tooltip" -> "Toggle item model shuffling on/off";
            case "fesuoy_randomizer.config.translation_enabled" -> "Enable Text Shuffling";
            case "fesuoy_randomizer.config.translation_enabled.tooltip" -> "Toggle translation shuffling on/off";
            case "fesuoy_randomizer.config.sound_scope" -> "Sound Shuffling";
            case "fesuoy_randomizer.config.atlas_scope" -> "Atlas Shuffling";
            case "fesuoy_randomizer.config.texture_scope" -> "Texture Shuffling";
            case "fesuoy_randomizer.config.block_models_scope" -> "Block Models";
            case "fesuoy_randomizer.config.item_models_scope" -> "Item Models";
            case "fesuoy_randomizer.config.translation_scope" -> "Text Shuffling";
            case "fesuoy_randomizer.config.sound_scope.tooltip" -> "Scope of sound shuffling";
            case "fesuoy_randomizer.config.atlas_scope.tooltip" -> "Which texture atlases to shuffle";
            case "fesuoy_randomizer.config.texture_scope.tooltip" -> "Scope of texture shuffling";
            case "fesuoy_randomizer.config.block_models_scope.tooltip" -> "Scope of block model swapping";
            case "fesuoy_randomizer.config.item_models_scope.tooltip" -> "Scope of item model swapping";
            case "fesuoy_randomizer.config.translation_scope.tooltip" -> "Scope of text shuffling";
            case "fesuoy_randomizer.config.atlas_shuffle_same_size_only" -> "Same-Size Only";
            case "fesuoy_randomizer.config.atlas_shuffle_same_size_only.tooltip" -> "Only shuffle atlas sprites with identical dimensions. Disable for broken-looking results.";
            case "fesuoy_randomizer.config.sound_shuffle_across_types" -> "Mix Short & Long Sounds";
            case "fesuoy_randomizer.config.sound_shuffle_across_types.tooltip" -> "Allow sounds of different types to be shuffled together";
            case "fesuoy_randomizer.config.sound_seed" -> "Sound Seed";
            case "fesuoy_randomizer.config.texture_seed" -> "Texture Seed";
            case "fesuoy_randomizer.config.model_seed" -> "Model Seed";
            case "fesuoy_randomizer.config.translation_seed" -> "Text Seed";
            case "fesuoy_randomizer.config.randomize" -> "Randomize";
            case "fesuoy_randomizer.config.apply_reload" -> "Apply & Reload";
            case "fesuoy_randomizer.config.done" -> "Done";
            case "fesuoy_randomizer.config.cancel" -> "Cancel";
            case "fesuoy_randomizer.config.scope.off",
                 "fesuoy_randomizer.config.atlas_scope.off" -> "Off";
            case "fesuoy_randomizer.config.scope.global" -> "Global";
            case "fesuoy_randomizer.config.scope.per_category" -> "Per Category";
            case "fesuoy_randomizer.config.scope.per_namespace" -> "Per Mod";
            case "fesuoy_randomizer.config.scope.everything" -> "Everything";
            case "fesuoy_randomizer.config.atlas_scope.blocks" -> "Blocks";
            case "fesuoy_randomizer.config.atlas_scope.items" -> "Items";
            case "fesuoy_randomizer.config.atlas_scope.particles" -> "Particles";
            case "fesuoy_randomizer.config.atlas_scope.all" -> "All Atlases";
            case "fesuoy_randomizer.config.atlas_scope.everything" -> "Everything";
            default -> key;
        };
    }
}
