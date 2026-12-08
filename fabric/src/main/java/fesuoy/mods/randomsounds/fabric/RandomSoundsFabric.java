package fesuoy.mods.randomsounds.fabric;

import fesuoy.mods.randomsounds.RandomSounds;
import fesuoy.mods.randomsounds.config.ConfigScreen;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.minecraft.client.Minecraft;

public class RandomSoundsFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) ->
            dispatcher.register(ClientCommands.literal("randomizerconfig").executes(commandContext -> {
                Minecraft.getInstance().execute(() ->
                    Minecraft.getInstance().gui.setScreen(new ConfigScreen(null))
                );
                return 1;
            }))
        );
        RandomSounds.init();
    }
}
