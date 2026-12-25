package com.gregtechceu.gtceu.api.capability.recipe;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import java.util.List;
public interface IRecipeHandler<T> {
    List<Object> getContents();
    List<T> handleRecipe(IO io, GTRecipe recipe, List<T> remaining, boolean simulate);
}
