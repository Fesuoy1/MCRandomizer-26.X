package fesuoy.mods.randomsounds.neoforge;

import fesuoy.mods.randomsounds.config.ConfigScreen;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

public class NeoForgeConfigRegistration {
    public static void register(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class,
            (modContainer, parent) -> new ConfigScreen(parent));
    }
}
