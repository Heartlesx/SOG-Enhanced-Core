package com.gregtechceu.gtceu.api.machine.trait;
import com.gregtechceu.gtceu.api.capability.recipe.*;
import java.util.*;
public class RecipeHandlerList {
    public RecipeHandlerGroup group = RecipeHandlerGroupDistinctness.BUS_DISTINCT;
    public Map<RecipeCapability<?>,List<IRecipeHandler<?>>> inputs = new HashMap<>();
    public RecipeHandlerGroup getGroup() { return group; }
    public List<IRecipeHandler<?>> getCapability(RecipeCapability<?> key) { return inputs.getOrDefault(key,List.of()); }
    public boolean hasCapability(RecipeCapability<?> key) { return inputs.containsKey(key); }
}
