package com.extrarawstyle.sogcore.gtceu.recipe;

import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability;
import com.gregtechceu.gtceu.api.machine.trait.RecipeHandlerGroupDistinctness;
import com.gregtechceu.gtceu.api.machine.trait.RecipeHandlerList;
import com.gregtechceu.gtceu.api.recipe.ingredient.FluidIngredient;
import com.gregtechceu.gtceu.api.recipe.ingredient.IntCircuitIngredient;
import com.gregtechceu.gtceu.api.recipe.ingredient.SizedIngredient;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.crafting.Ingredient;

// One instance per RecipeRunner.handleContents invocation. No state survives a search.
public final class BusSimulation {
    private final boolean eligible;
    private Object circuit;
    private Object inventory;
    private Object tank;
    private Map<RecipeCapability<?>, List<Object>> failure;

    public BusSimulation(Map<RecipeCapability<?>, List<Object>> inputs,
                         Map<?, List<RecipeHandlerList>> groups) {
        eligible = supported(inputs, groups.get(RecipeHandlerGroupDistinctness.BYPASS_DISTINCT));
    }

    private static boolean supported(Map<RecipeCapability<?>, List<Object>> inputs,
                                     List<RecipeHandlerList> bypass) {
        for (var entry : inputs.entrySet()) {
            var key = entry.getKey();
            if (key != ItemRecipeCapability.CAP && key != FluidRecipeCapability.CAP) return false;
            if (bypass != null) {
                for (var bus : bypass) {
                    if (bus.hasCapability(key)) return false;
                }
            }
            for (Object value : entry.getValue()) {
                if (key == FluidRecipeCapability.CAP) {
                    if (value.getClass() != FluidIngredient.class) return false;
                } else {
                    if (value.getClass() == SizedIngredient.class) value = ((SizedIngredient) value).getInner();
                    if (value.getClass() != Ingredient.class && value.getClass() != IntCircuitIngredient.class)
                        return false;
                }
            }
        }
        return true;
    }

    private static Object resolve(Object handler) {
        return handler instanceof ProxyTarget proxy ? proxy.sec$inventory() : handler;
    }

    public Map<RecipeCapability<?>, List<Object>> previousFailure(RecipeHandlerList group) {
        if (!eligible) return null;
        var items = group.getCapability(ItemRecipeCapability.CAP);
        var fluids = group.getCapability(FluidRecipeCapability.CAP);
        if (items.size() != 3 || fluids.size() != 2
                || !(resolve(items.get(2)) instanceof InputSlot item) || !item.sec$empty()
                || !(resolve(fluids.get(1)) instanceof InputSlot fluid) || !fluid.sec$empty()) {
            circuit = null;
            return null;
        }

        Object board = resolve(items.get(0));
        Object shared = resolve(items.get(1));
        Object liquid = resolve(fluids.get(0));
        if (circuit != null && board == circuit && shared == inventory && liquid == tank) return failure;
        if (!Inputs.shared(board) || !Inputs.shared(shared) || !Inputs.shared(liquid)) {
            circuit = null;
            return null;
        }
        failure = null;
        circuit = board;
        inventory = shared;
        tank = liquid;
        return null;
    }

    public void remember(Map<RecipeCapability<?>, List<Object>> remainder) {
        if (circuit != null && !remainder.isEmpty()) failure = remainder;
    }
}
