package fesuoy.mods.randomsounds.mixin;

import fesuoy.mods.randomsounds.randomizer.TranslationRandomizer;
import net.minecraft.locale.Language;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;

@Mixin(Language.class)
public class LanguageGetOrDefaultMixin {
    @ModifyReturnValue(
        method = "getOrDefault(Ljava/lang/String;)Ljava/lang/String;",
        at = @At("RETURN")
    )
    private String randomizeTranslation(String original, String key) {
        return TranslationRandomizer.getShuffled(key, original);
    }
}
