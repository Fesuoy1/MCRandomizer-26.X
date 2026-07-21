package fesuoy.mods.randomsounds.config;

public class ModConfig {
    public long soundSeed;
    public long textureSeed;
    public long modelSeed;
    public long translationSeed;
    public boolean soundEnabled;
    public ShuffleScope soundScope = ShuffleScope.GLOBAL;
    public boolean atlasEnabled;
    public AtlasScope atlasScope = AtlasScope.ALL;
    public boolean textureEnabled;
    public ShuffleScope textureScope = ShuffleScope.GLOBAL;
    public boolean blockModelEnabled;
    public ShuffleScope blockModelScope = ShuffleScope.GLOBAL;
    public boolean itemModelEnabled;
    public ShuffleScope itemModelScope = ShuffleScope.GLOBAL;
    public boolean translationEnabled;
    public ShuffleScope translationScope = ShuffleScope.GLOBAL;
    public boolean atlasShuffleSameSizeOnly = true;
    public boolean soundShuffleAcrossTypes = true;

    public ModConfig copy() {
        ModConfig c = new ModConfig();
        c.soundSeed = this.soundSeed;
        c.textureSeed = this.textureSeed;
        c.modelSeed = this.modelSeed;
        c.translationSeed = this.translationSeed;
        c.soundEnabled = this.soundEnabled;
        c.soundScope = this.soundScope;
        c.atlasEnabled = this.atlasEnabled;
        c.atlasScope = this.atlasScope;
        c.textureEnabled = this.textureEnabled;
        c.textureScope = this.textureScope;
        c.blockModelEnabled = this.blockModelEnabled;
        c.blockModelScope = this.blockModelScope;
        c.itemModelEnabled = this.itemModelEnabled;
        c.itemModelScope = this.itemModelScope;
        c.translationEnabled = this.translationEnabled;
        c.translationScope = this.translationScope;
        c.atlasShuffleSameSizeOnly = this.atlasShuffleSameSizeOnly;
        c.soundShuffleAcrossTypes = this.soundShuffleAcrossTypes;
        return c;
    }

    public void normalize() {
        if (soundScope == null) soundScope = ShuffleScope.GLOBAL;
        if (atlasScope == null) atlasScope = AtlasScope.ALL;
        if (textureScope == null) textureScope = ShuffleScope.GLOBAL;
        if (blockModelScope == null) blockModelScope = ShuffleScope.GLOBAL;
        if (itemModelScope == null) itemModelScope = ShuffleScope.GLOBAL;
        if (translationScope == null) translationScope = ShuffleScope.GLOBAL;
    }
}
