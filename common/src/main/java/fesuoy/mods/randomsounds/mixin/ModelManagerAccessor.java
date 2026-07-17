package fesuoy.mods.randomsounds.mixin;

import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(ModelManager.class)
public interface ModelManagerAccessor {
    @Accessor("bakedItemStackModels")
    Map<Identifier, ItemModel> getBakedItemStackModels();

    @Accessor("bakedItemStackModels")
    void setBakedItemStackModels(Map<Identifier, ItemModel> bakedItemStackModels);
}
