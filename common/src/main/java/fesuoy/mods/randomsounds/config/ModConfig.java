package fesuoy.mods.randomsounds.config;

public class ModConfig {
    public int configVersion = 1;
    public long soundSeed;
    public long textureSeed;
    public long modelSeed;
    public long translationSeed;
    public boolean soundEnabled;
    public ShuffleScope soundScope = ShuffleScope.OFF;
    public boolean atlasEnabled;
    public AtlasScope atlasScope = AtlasScope.OFF;
    public boolean textureEnabled;
    public ShuffleScope textureScope = ShuffleScope.OFF;
    public boolean blockModelEnabled;
    public ShuffleScope blockModelScope = ShuffleScope.OFF;
    public boolean itemModelEnabled;
    public ShuffleScope itemModelScope = ShuffleScope.OFF;
    public boolean translationEnabled;
    public ShuffleScope translationScope = ShuffleScope.OFF;
    public boolean atlasShuffleSameSizeOnly = true;
    public boolean soundShuffleAcrossTypes = true;

    public void normalize() {
        if (soundScope == null) soundScope = ShuffleScope.OFF;
        if (atlasScope == null) atlasScope = AtlasScope.OFF;
        if (textureScope == null) textureScope = ShuffleScope.OFF;
        if (blockModelScope == null) blockModelScope = ShuffleScope.OFF;
        if (itemModelScope == null) itemModelScope = ShuffleScope.OFF;
        if (translationScope == null) translationScope = ShuffleScope.OFF;

        if (configVersion < 2) {
            soundEnabled = soundEnabled || soundScope != ShuffleScope.OFF;
            atlasEnabled = atlasEnabled || atlasScope != AtlasScope.OFF;
            textureEnabled = textureEnabled || textureScope != ShuffleScope.OFF;
            blockModelEnabled = blockModelEnabled || blockModelScope != ShuffleScope.OFF;
            itemModelEnabled = itemModelEnabled || itemModelScope != ShuffleScope.OFF;
            translationEnabled = translationEnabled || translationScope != ShuffleScope.OFF;
            configVersion = 2;
        }
    }
}
