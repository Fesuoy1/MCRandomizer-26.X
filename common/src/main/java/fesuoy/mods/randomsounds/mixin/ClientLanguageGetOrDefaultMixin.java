package fesuoy.mods.randomsounds.mixin;

import fesuoy.mods.randomsounds.randomizer.TranslationRandomizer;
import net.minecraft.client.resources.language.ClientLanguage;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientLanguage.class)
public class ClientLanguageGetOrDefaultMixin {
    @ModifyReturnValue(
        method = "getOrDefault(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;",
        at = @At("RETURN")
    )
    private String randomizeTranslation(String original, String key, String defaultValue) {
        // The one-argument Language method delegates here; its own hook handles that call.
        if (key.equals(defaultValue)) return original;
        return TranslationRandomizer.getShuffled(key, original);
    }
}
