package fesuoy.mods.randomsounds.fabric.mixin;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import fesuoy.mods.randomsounds.config.ConfigScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {
    @Inject(method = "handleCommands", at = @At("TAIL"))
    private void addRandomizerConfigCommand(ClientboundCommandsPacket packet, CallbackInfo ci) {
        ((ClientPacketListener) (Object) this).getCommands().register(
            LiteralArgumentBuilder.<ClientSuggestionProvider>literal("randomizerconfig").executes(context -> 1)
        );
    }

    @Inject(method = "sendCommand", at = @At("HEAD"), cancellable = true)
    private void openRandomizerConfig(String command, CallbackInfo ci) {
        if (command.equals("randomizerconfig")) {
            Minecraft.getInstance().execute(() ->
                Minecraft.getInstance().gui.setScreen(new ConfigScreen(null))
            );
            ci.cancel();
        }
    }
}
