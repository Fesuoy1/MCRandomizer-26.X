package fesuoy.mods.randomsounds.mixin;

import net.minecraft.client.resources.language.ClientLanguage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.Map;

@Mixin(ClientLanguage.class)
public interface ClientLanguageAccessor {
    @Accessor("storage")
    Map<String, String> getStorage();

    @Accessor("defaultRightToLeft")
    boolean getDefaultRightToLeft();

    @Invoker("<init>")
    static ClientLanguage invokeConstructor(Map<String, String> storage, boolean defaultRightToLeft) {
        throw new AssertionError("Mixin invoker not transformed");
    }
}