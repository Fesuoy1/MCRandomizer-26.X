Modrinth page: https://modrinth.com/mod/fesuoy-randomizer

## Want your Minecraft to feel a little less predictable?

Ever wish the sounds you hear, the textures you see, and the models in your world weren't always the same old thing? This mod randomly shuffles them around so every session feels a bit different.

## What Gets Shuffled

- **Sounds** -- Sound events get mixed up so you might hear something unexpected.
- **Textures** -- Both atlas sprites (blocks, items, particles) and regular textures get shuffled.
- **Models** -- Block and item models get swapped around for a "fresh" look.

Everything is client-side only, so it won't affect servers you join.

## Configuration

The mod is controlled by a config file at `<game_dir>/config/fesuoy_randomizer.json`. **By default, all shuffle domains are disabled.** Each shuffle domain can be toggled on or off independently, and you can choose how things get grouped:

- **OFF** -- leave it alone.
- **GLOBAL** -- shuffle everything together.
- **PER_CATEGORY** -- shuffle only within each category.
- **PER_NAMESPACE** -- shuffle only within each mod's namespace.

For atlas textures there are extra options to pick which atlases get shuffled: **BLOCKS**, **ITEMS**, **PARTICLES**, or **ALL**.

You can also set a seed for a deterministic shuffle, or leave it at `0` to get a brand new random mix every time.

The configuration screen can be opened in-game with `/randomizerconfig`.

## Dependencies

### Fabric
- [Fabric API](https://modrinth.com/mod/fabric-api)
- [Mod Menu](https://modrinth.com/mod/modmenu) (optional)

### NeoForge
- None
