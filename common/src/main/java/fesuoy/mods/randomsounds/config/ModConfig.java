package fesuoy.mods.randomsounds.config;

public class ModConfig {
    public long soundSeed;
    public long textureSeed;
    public long modelSeed;
    public long translationSeed;
    public ShuffleScope soundScope = ShuffleScope.OFF;
    public AtlasScope atlasScope = AtlasScope.OFF;
    public ShuffleScope textureScope = ShuffleScope.OFF;
    public ShuffleScope blockModelScope = ShuffleScope.OFF;
    public ShuffleScope itemModelScope = ShuffleScope.OFF;
    public ShuffleScope translationScope = ShuffleScope.OFF;

    public ModConfig copy() {
        ModConfig c = new ModConfig();
        c.soundSeed = this.soundSeed;
        c.textureSeed = this.textureSeed;
        c.modelSeed = this.modelSeed;
        c.translationSeed = this.translationSeed;
        c.soundScope = this.soundScope;
        c.atlasScope = this.atlasScope;
        c.textureScope = this.textureScope;
        c.blockModelScope = this.blockModelScope;
        c.itemModelScope = this.itemModelScope;
        c.translationScope = this.translationScope;
        return c;
    }

    public void normalize() {
        if (soundScope == null) soundScope = ShuffleScope.OFF;
        if (atlasScope == null) atlasScope = AtlasScope.OFF;
        if (textureScope == null) textureScope = ShuffleScope.OFF;
        if (blockModelScope == null) blockModelScope = ShuffleScope.OFF;
        if (itemModelScope == null) itemModelScope = ShuffleScope.OFF;
        if (translationScope == null) translationScope = ShuffleScope.OFF;
    }
}
