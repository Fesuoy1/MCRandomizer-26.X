package fesuoy.mods.randomsounds.neoforge;

import fesuoy.mods.randomsounds.RandomSounds;
import fesuoy.mods.randomsounds.config.ConfigScreen;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;

@Mod(RandomSounds.MOD_ID)
public class RandomSoundsNeoForge {
    public RandomSoundsNeoForge(ModContainer container) {
        NeoForgeConfigRegistration.register(container);
        NeoForge.EVENT_BUS.addListener(RandomSoundsNeoForge::registerClientCommands);
        RandomSounds.init();
    }

    private static void registerClientCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("randomizerconfig").executes(context -> {
            Minecraft.getInstance().gui.setScreen(new ConfigScreen(null));
            return 1;
        }));
    }
}
