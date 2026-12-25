package com.gregtechceu.gtceu.api.recipe.ingredient;
import net.minecraft.world.item.crafting.Ingredient;
public class SizedIngredient extends Ingredient {
    private final Ingredient inner;
    public SizedIngredient(Ingredient inner) { this.inner = inner; }
    public Ingredient getInner() { return inner; }
}
