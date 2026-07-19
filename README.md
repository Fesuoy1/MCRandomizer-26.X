Modrinth page: https://modrinth.com/mod/fesuoy-randomizer

## Want your Minecraft to look chaotic?

Ever wish the sounds you hear, the textures you see, and the models in your world weren't always the same old thing? This mod randomizes them around so every session looks different.

## What Gets Shuffled

- **Sounds** -- Sound events get mixed up so you might hear something unexpected.
- **Textures** -- Both sprites (items, particles) and regular textures (blocks, etc.) get shuffled.
- **Models** -- Block and item models get swapped around for a "fresh" look.
- **Texts** -- Localized labels and text strings get shuffled around.

Everything is client-side only, so it won't affect servers you join.

## Configuration

The mod is controlled by a config file at `<game_dir>/config/fesuoy_randomizer.json`. **By default, all shuffle domains are disabled.** Each shuffle domain can be toggled on or off independently, and you can choose how things get grouped:

- **OFF** -- leave it alone.
- **GLOBAL** -- shuffle everything together.
- **PER_CATEGORY** -- shuffle only within each category.
- **PER_NAMESPACE** -- shuffle only within each mod's namespace.

For atlas textures there are extra options to pick which atlases get shuffled: **BLOCKS**, **ITEMS**, **PARTICLES**, or **ALL**. Text shuffling supports **GLOBAL** and **PER_NAMESPACE**, where the latter groups keys by their first segment such as `block`, `item`, or `gui`.

You can also set a seed for a deterministic shuffle, or leave it at `0` to generate a hidden, random seed every time.

The configuration screen can be opened in-game with `/randomizerconfig` or via Mod Menu.

## Dependencies

### Fabric
- [Mod Menu](https://modrinth.com/mod/modmenu) (optional)

### NeoForge
- None
