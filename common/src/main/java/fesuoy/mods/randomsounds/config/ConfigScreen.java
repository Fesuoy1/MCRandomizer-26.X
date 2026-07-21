package fesuoy.mods.randomsounds.config;

import fesuoy.mods.randomsounds.randomizer.SeedManager;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.levelgen.RandomSupport;

import java.util.Arrays;
import java.util.function.Consumer;

public class ConfigScreen extends Screen {
    private static final int WIDE = 310;
    private static final int HALF = 150;

    private static final ShuffleScope[] SOUND_VALUES = {ShuffleScope.OFF, ShuffleScope.GLOBAL, ShuffleScope.PER_CATEGORY, ShuffleScope.PER_NAMESPACE};
    private static final ShuffleScope[] TEXTURE_VALUES = {ShuffleScope.OFF, ShuffleScope.GLOBAL, ShuffleScope.PER_CATEGORY, ShuffleScope.PER_NAMESPACE};
    private static final ShuffleScope[] BLOCK_MODEL_VALUES = {ShuffleScope.OFF, ShuffleScope.GLOBAL, ShuffleScope.PER_NAMESPACE};
    private static final ShuffleScope[] ITEM_MODEL_VALUES = {ShuffleScope.OFF, ShuffleScope.GLOBAL, ShuffleScope.PER_NAMESPACE};
    private static final ShuffleScope[] TRANSLATION_VALUES = {ShuffleScope.OFF, ShuffleScope.GLOBAL, ShuffleScope.PER_NAMESPACE};
    private static final AtlasScope[] ATLAS_VALUES = {AtlasScope.OFF, AtlasScope.BLOCKS, AtlasScope.ITEMS, AtlasScope.PARTICLES, AtlasScope.ALL};

    private static final String SCOPE_PREFIX = "fesuoy_randomizer.config.scope.";
    private static final String ATLAS_PREFIX = "fesuoy_randomizer.config.atlas_scope.";

    private final Screen parent;
    private ModConfig initialConfig;
    private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
    private ScrollableLayout bodyScroll;
    private Button applyButton;
    private Button doneButton;
    private Button cancelButton;

    private long soundSeed;
    private long textureSeed;
    private long modelSeed;
    private long translationSeed;
    private ShuffleScope soundScope;
    private AtlasScope atlasScope;
    private ShuffleScope textureScope;
    private ShuffleScope blockModelScope;
    private ShuffleScope itemModelScope;
    private ShuffleScope translationScope;

    public ConfigScreen(Screen parent) {
        super(text("fesuoy_randomizer.config.title"));
        this.parent = parent;
        this.initialConfig = ConfigStore.load();
        this.soundSeed = initialConfig.soundSeed;
        this.textureSeed = initialConfig.textureSeed;
        this.modelSeed = initialConfig.modelSeed;
        this.translationSeed = initialConfig.translationSeed;
        this.soundScope = initialConfig.soundScope;
        this.atlasScope = initialConfig.atlasScope;
        this.textureScope = initialConfig.textureScope;
        this.blockModelScope = initialConfig.blockModelScope;
        this.itemModelScope = initialConfig.itemModelScope;
        this.translationScope = initialConfig.translationScope;
    }

    @Override
    protected void init() {
        this.layout.addTitleHeader(this.title, this.font);

        GridLayout body = new GridLayout().columnSpacing(10).rowSpacing(6);
        body.defaultCellSetting().alignHorizontallyCenter();
        var grid = body.createRowHelper(2);

        grid.addChild(new StringWidget(Component.literal("\u00a7l").append(text("fesuoy_randomizer.config.sounds_header")), this.font), 2);

        grid.addChild(cycle("fesuoy_randomizer.config.sound_scope", "fesuoy_randomizer.config.sound_scope.tooltip", SCOPE_PREFIX, SOUND_VALUES, soundScope, v -> soundScope = v), 2);

        var soundSeedBox = new EditBox(this.font, HALF, 20, text("fesuoy_randomizer.config.sound_seed"));
        soundSeedBox.setValue(String.valueOf(soundSeed));
        soundSeedBox.setResponder(s -> {
            try { soundSeed = Long.parseLong(s); } catch (NumberFormatException ignored) {}
        });
        grid.addChild(soundSeedBox);
        grid.addChild(Button.builder(text("fesuoy_randomizer.config.randomize"), b -> {
            soundSeed = RandomSupport.generateUniqueSeed();
            soundSeedBox.setValue(String.valueOf(soundSeed));
        }).size(140, 20).tooltip(Tooltip.create(Component.literal("Generate a new random sound seed"))).build());

        grid.addChild(new StringWidget(Component.literal("\u00a7l").append(text("fesuoy_randomizer.config.textures_header")), this.font), 2);

        grid.addChild(cycle("fesuoy_randomizer.config.atlas_scope", "fesuoy_randomizer.config.atlas_scope.tooltip", ATLAS_PREFIX, ATLAS_VALUES, atlasScope, v -> atlasScope = v), 2);
        grid.addChild(cycle("fesuoy_randomizer.config.texture_scope", "fesuoy_randomizer.config.texture_scope.tooltip", SCOPE_PREFIX, TEXTURE_VALUES, textureScope, v -> textureScope = v), 2);

        var textureSeedBox = new EditBox(this.font, HALF, 20, text("fesuoy_randomizer.config.texture_seed"));
        textureSeedBox.setValue(String.valueOf(textureSeed));
        textureSeedBox.setResponder(s -> {
            try { textureSeed = Long.parseLong(s); } catch (NumberFormatException ignored) {}
        });
        grid.addChild(textureSeedBox);
        grid.addChild(Button.builder(text("fesuoy_randomizer.config.randomize"), b -> {
            textureSeed = RandomSupport.generateUniqueSeed();
            textureSeedBox.setValue(String.valueOf(textureSeed));
        }).size(140, 20).tooltip(Tooltip.create(Component.literal("Generate a new random texture seed"))).build());

        grid.addChild(new StringWidget(Component.literal("\u00a7l").append(text("fesuoy_randomizer.config.models_header")), this.font), 2);

        grid.addChild(cycle("fesuoy_randomizer.config.block_models_scope", "fesuoy_randomizer.config.block_models_scope.tooltip", SCOPE_PREFIX, BLOCK_MODEL_VALUES, blockModelScope, v -> blockModelScope = v), 2);
        grid.addChild(cycle("fesuoy_randomizer.config.item_models_scope", "fesuoy_randomizer.config.item_models_scope.tooltip", SCOPE_PREFIX, ITEM_MODEL_VALUES, itemModelScope, v -> itemModelScope = v), 2);

        var modelSeedBox = new EditBox(this.font, HALF, 20, text("fesuoy_randomizer.config.model_seed"));
        modelSeedBox.setValue(String.valueOf(modelSeed));
        modelSeedBox.setResponder(s -> {
            try { modelSeed = Long.parseLong(s); } catch (NumberFormatException ignored) {}
        });
        grid.addChild(modelSeedBox);
        grid.addChild(Button.builder(text("fesuoy_randomizer.config.randomize"), b -> {
            modelSeed = RandomSupport.generateUniqueSeed();
            modelSeedBox.setValue(String.valueOf(modelSeed));
        }).size(140, 20).tooltip(Tooltip.create(Component.literal("Generate a new random model seed"))).build());

        grid.addChild(new StringWidget(Component.literal("\u00a7l").append(text("fesuoy_randomizer.config.translations_header")), this.font), 2);

        grid.addChild(cycle("fesuoy_randomizer.config.translation_scope", "fesuoy_randomizer.config.translation_scope.tooltip", SCOPE_PREFIX, TRANSLATION_VALUES, translationScope, v -> translationScope = v), 2);

        var translationSeedBox = new EditBox(this.font, HALF, 20, text("fesuoy_randomizer.config.translation_seed"));
        translationSeedBox.setValue(String.valueOf(translationSeed));
        translationSeedBox.setResponder(s -> {
            try { translationSeed = Long.parseLong(s); } catch (NumberFormatException ignored) {}
        });
        grid.addChild(translationSeedBox);
        grid.addChild(Button.builder(text("fesuoy_randomizer.config.randomize"), b -> {
            translationSeed = RandomSupport.generateUniqueSeed();
            translationSeedBox.setValue(String.valueOf(translationSeed));
        }).size(140, 20).tooltip(Tooltip.create(Component.literal("Generate a new random translation seed"))).build());

        this.bodyScroll = new ScrollableLayout(this.minecraft, body, this.layout.getContentHeight());
        this.layout.addToContents(this.bodyScroll);

        this.applyButton = Button.builder(text("fesuoy_randomizer.config.apply_reload"), b -> {
                save();
                minecraft.reloadResourcePacks();
                updateInitialConfig();
            })
            .size(1, 20).tooltip(Tooltip.create(Component.literal("Save changes and apply immediately by reloading resources"))).build();

        this.doneButton = Button.builder(text("fesuoy_randomizer.config.done"), b -> {
                if (isDirty()) {
                    save();
                    minecraft.reloadResourcePacks();
                }
                minecraft.gui.setScreen(parent);
            })
            .size(1, 20).tooltip(Tooltip.create(Component.literal("Save changes, apply, and close"))).build();

        this.cancelButton = Button.builder(text("fesuoy_randomizer.config.cancel"), b -> { minecraft.gui.setScreen(parent); })
            .size(1, 20).tooltip(Tooltip.create(Component.literal("Discard changes and close"))).build();

        LinearLayout footer = LinearLayout.vertical().spacing(4);
        footer.defaultCellSetting().alignHorizontallyCenter();
        footer.addChild(this.applyButton);

        LinearLayout footerRow = LinearLayout.horizontal().spacing(8);
        footerRow.defaultCellSetting().alignHorizontallyCenter();
        footerRow.addChild(this.doneButton);
        footerRow.addChild(this.cancelButton);
        footer.addChild(footerRow);
        this.layout.setFooterHeight(48);
        this.layout.addToFooter(footer);

        this.layout.visitWidgets(this::addRenderableWidget);
        this.repositionElements();
    }

    @Override
    protected void repositionElements() {
        int footerWidth = Math.max(1, Math.min(480, this.width - 32));
        int footerHalf = Math.max(1, (footerWidth - 8) / 2);
        if (this.applyButton != null) {
            this.applyButton.setWidth(footerWidth);
            this.doneButton.setWidth(footerHalf);
            this.cancelButton.setWidth(footerHalf);
        }
        if (this.bodyScroll != null) {
            this.bodyScroll.arrangeElements();
            this.bodyScroll.setMaxHeight(this.layout.getContentHeight());
        }
        this.layout.arrangeElements();
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    private void save() {
        ModConfig cfg = new ModConfig();
        cfg.soundSeed = soundSeed;
        cfg.textureSeed = textureSeed;
        cfg.modelSeed = modelSeed;
        cfg.translationSeed = translationSeed;
        cfg.soundScope = soundScope;
        cfg.atlasScope = atlasScope;
        cfg.textureScope = textureScope;
        cfg.blockModelScope = blockModelScope;
        cfg.itemModelScope = itemModelScope;
        cfg.translationScope = translationScope;

        ConfigStore.save(cfg);
        SeedManager.init(cfg);
    }

    private boolean isDirty() {
        return soundSeed != initialConfig.soundSeed
            || textureSeed != initialConfig.textureSeed
            || modelSeed != initialConfig.modelSeed
            || translationSeed != initialConfig.translationSeed
            || soundScope != initialConfig.soundScope
            || atlasScope != initialConfig.atlasScope
            || textureScope != initialConfig.textureScope
            || blockModelScope != initialConfig.blockModelScope
            || itemModelScope != initialConfig.itemModelScope
            || translationScope != initialConfig.translationScope;
    }

    private void updateInitialConfig() {
        initialConfig.soundSeed = soundSeed;
        initialConfig.textureSeed = textureSeed;
        initialConfig.modelSeed = modelSeed;
        initialConfig.translationSeed = translationSeed;
        initialConfig.soundScope = soundScope;
        initialConfig.atlasScope = atlasScope;
        initialConfig.textureScope = textureScope;
        initialConfig.blockModelScope = blockModelScope;
        initialConfig.itemModelScope = itemModelScope;
        initialConfig.translationScope = translationScope;
    }

    private <T extends Enum<T>> Button cycle(String key, String tooltipKey, String valuePrefix, T[] values, T initialValue, Consumer<T> setter) {
        var ref = new Object() {
            int index = Math.max(0, Arrays.asList(values).indexOf(initialValue));
            T value = values[index];
        };
        return Button.builder(
            label(key, valuePrefix, ref.value),
            b -> {
                ref.index = (ref.index + 1) % values.length;
                ref.value = values[ref.index];
                setter.accept(ref.value);
                b.setMessage(label(key, valuePrefix, ref.value));
            }
        ).size(WIDE, 20).tooltip(Tooltip.create(text(tooltipKey))).build();
    }

    private static Component label(String key, String valuePrefix, Enum<?> value) {
        return text(key)
            .append(Component.literal(": "))
            .append(text(valuePrefix + value.name().toLowerCase()));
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
            case "fesuoy_randomizer.config.translations_header" -> "Texts";
            case "fesuoy_randomizer.config.sound_scope" -> "Sound Shuffling";
            case "fesuoy_randomizer.config.atlas_scope" -> "Atlas Sprite Shuffling";
            case "fesuoy_randomizer.config.texture_scope" -> "Texture Shuffling";
            case "fesuoy_randomizer.config.block_models_scope" -> "Block Model Shuffling";
            case "fesuoy_randomizer.config.item_models_scope" -> "Item Model Shuffling";
            case "fesuoy_randomizer.config.translation_scope" -> "Text Shuffling";
            case "fesuoy_randomizer.config.sound_scope.tooltip" -> "Scope of sound shuffling";
            case "fesuoy_randomizer.config.atlas_scope.tooltip" -> "Which texture atlases to shuffle";
            case "fesuoy_randomizer.config.texture_scope.tooltip" -> "Scope of texture shuffling";
            case "fesuoy_randomizer.config.block_models_scope.tooltip" -> "Scope of block model swapping";
            case "fesuoy_randomizer.config.item_models_scope.tooltip" -> "Scope of item model swapping";
            case "fesuoy_randomizer.config.translation_scope.tooltip" -> "Scope of text shuffling";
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
            case "fesuoy_randomizer.config.atlas_scope.blocks" -> "Blocks";
            case "fesuoy_randomizer.config.atlas_scope.items" -> "Items";
            case "fesuoy_randomizer.config.atlas_scope.particles" -> "Particles";
            case "fesuoy_randomizer.config.atlas_scope.all" -> "All Atlases";
            default -> key;
        };
    }
}
