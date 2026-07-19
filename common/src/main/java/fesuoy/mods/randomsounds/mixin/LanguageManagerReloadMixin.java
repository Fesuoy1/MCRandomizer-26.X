package fesuoy.mods.randomsounds.mixin;

import fesuoy.mods.randomsounds.randomizer.TranslationRandomizer;
import net.minecraft.client.resources.language.LanguageManager;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LanguageManager.class)
public class LanguageManagerReloadMixin {
    @Inject(method = "onResourceManagerReload", at = @At("HEAD"))
    private void clearRandomizedTranslations(ResourceManager resourceManager, CallbackInfo ci) {
        TranslationRandomizer.clear();
    }

    @Inject(method = "onResourceManagerReload", at = @At("TAIL"))
    private void randomizeTranslations(ResourceManager resourceManager, CallbackInfo ci) {
        TranslationRandomizer.reload();
    }
}
