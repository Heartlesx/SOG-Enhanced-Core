package com.gregtechceu.gtceu.api.recipe;
import com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
public class GTRecipe implements Recipe<Object> {
    public final Map<RecipeCapability<?>, List<Content>> inputs = new HashMap<>();
    public ItemStack m_8043_(RegistryAccess access) { return ItemStack.f_41583_; }
}
