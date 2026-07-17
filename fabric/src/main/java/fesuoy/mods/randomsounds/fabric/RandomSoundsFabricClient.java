package fesuoy.mods.randomsounds.fabric;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import fesuoy.mods.randomsounds.config.ConfigScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.client.Minecraft;

public class RandomSoundsFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(LiteralArgumentBuilder.<net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource>literal("randomizerconfig").executes(context -> {
                Minecraft.getInstance().execute(() ->
                    Minecraft.getInstance().gui.setScreen(new ConfigScreen(null))
                );
                return 1;
            }))
        );
    }
}
