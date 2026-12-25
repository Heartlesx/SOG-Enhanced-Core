package com.extrarawstyle.sogcore.mixin.gtceu.recipe;

import com.gregtechceu.gtceu.api.capability.recipe.IRecipeHandler;
import com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability;
import com.gregtechceu.gtceu.api.machine.trait.RecipeHandlerList;
import com.gregtechceu.gtceu.api.machine.trait.RecipeHandlerGroupDistinctness;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.extrarawstyle.sogcore.gtceu.recipe.Inputs;
import com.extrarawstyle.sogcore.gtceu.recipe.InputSlot;
import com.extrarawstyle.sogcore.gtceu.recipe.ProxyTarget;
import java.util.IdentityHashMap;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = {
        "com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability",
        "com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability"
}, remap = false)
abstract class ParallelInputsMixin {
    // Check each capability independently before GT allocates its distinct-bus map.
    @WrapOperation(method = "getInputContents", require = 1, remap = false,
            at = @At(value = "INVOKE", remap = false, target =
                    "Lcom/gregtechceu/gtceu/api/machine/trait/RecipeHandlerList;hasCapability("
                    + "Lcom/gregtechceu/gtceu/api/capability/recipe/RecipeCapability;)Z"))
    private static boolean sec$include(RecipeHandlerList group, RecipeCapability<?> capability,
            Operation<Boolean> original,
            @Share("inventory") LocalRef<IdentityHashMap<Object, List<Object>>> inventory,
            @Share("previous") LocalRef<Object[]> previous) {
        if (!original.call(group, capability)) return false;
        if (group.getGroup() != RecipeHandlerGroupDistinctness.BUS_DISTINCT) return true;
        List<IRecipeHandler<?>> handlers = group.getCapability(capability);
        int last = handlers.size() - 1;
        if (last != 1 && last != 2) return true;
        Object slot = sec$target(handlers.get(last));
        if (slot != null && (!(slot instanceof InputSlot input) || !input.sec$empty())) return true;

        // GT takes the maximum across buses. Empty private slots with the same
        // ordered shared sources give identical candidates within this call.
        Object first = sec$target(handlers.get(0));
        Object second = last == 2 ? sec$target(handlers.get(1)) : null;
        if (first == null && second == null) return false;
        Object[] pair = previous.get();
        if (pair != null && pair[0] == first && pair[1] == second) return false;
        if (!Inputs.shared(first) || (last == 2 && !Inputs.shared(second))) return true;
        if (pair == null) {
            pair = new Object[2];
            previous.set(pair);
        }
        pair[0] = first;
        pair[1] = second;
        return !sec$contents(handlers.get(0), first, inventory, null).isEmpty()
                || (last == 2 && !sec$contents(handlers.get(1), second, inventory, null).isEmpty());
    }

    private static Object sec$target(Object handler) {
        return handler instanceof ProxyTarget proxy ? proxy.sec$inventory() : handler;
    }

    @WrapOperation(method = "getInputContents", require = 2, remap = false,
            at = @At(value = "INVOKE", remap = false, target =
                    "Lcom/gregtechceu/gtceu/api/capability/recipe/IRecipeHandler;getContents()Ljava/util/List;"))
    private static List<Object> sec$read(IRecipeHandler<?> handler, Operation<List<Object>> original,
            @Share("inventory") LocalRef<IdentityHashMap<Object, List<Object>>> inventory) {
        Object target = sec$target(handler);
        if (Inputs.empty(target)) return List.of();
        if (!Inputs.shared(target)) return original.call(handler);
        return sec$contents(handler, target, inventory, original);
    }

    private static List<Object> sec$contents(IRecipeHandler<?> handler, Object target,
            LocalRef<IdentityHashMap<Object, List<Object>>> inventory, Operation<List<Object>> original) {
        IdentityHashMap<Object, List<Object>> cache = inventory.get();
        if (cache == null) {
            cache = new IdentityHashMap<>();
            inventory.set(cache);
        }
        List<Object> contents = cache.get(target);
        if (contents == null) {
            contents = original == null ? handler.getContents() : original.call(handler);
            cache.put(target, contents);
        }
        return contents;
    }
}
