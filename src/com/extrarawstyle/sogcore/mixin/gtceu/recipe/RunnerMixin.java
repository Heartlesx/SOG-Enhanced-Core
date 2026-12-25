package com.extrarawstyle.sogcore.mixin.gtceu.recipe;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability;
import com.gregtechceu.gtceu.api.machine.trait.RecipeHandlerList;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.extrarawstyle.sogcore.gtceu.recipe.BusSimulation;
import java.util.List;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.gregtechceu.gtceu.api.recipe.RecipeRunner", remap = false)
abstract class RunnerMixin {
    // Only the first call simulates an independent bus. GT selects and consumes the winner.
    @WrapOperation(method = "handleContents", require = 1, remap = false,
            at = @At(value = "INVOKE", ordinal = 0, remap = false, target =
                    "Lcom/gregtechceu/gtceu/api/machine/trait/RecipeHandlerList;handleRecipe("
                    + "Lcom/gregtechceu/gtceu/api/capability/recipe/IO;"
                    + "Lcom/gregtechceu/gtceu/api/recipe/GTRecipe;Ljava/util/Map;Z)Ljava/util/Map;"))
    private Map<RecipeCapability<?>, List<Object>> sec$simulateBus(
            RecipeHandlerList group, IO io, GTRecipe recipe, Map<RecipeCapability<?>, List<Object>> inputs,
            boolean simulate, Operation<Map<RecipeCapability<?>, List<Object>>> original,
            @Local(ordinal = 0) Map<?, List<RecipeHandlerList>> groups,
            @Share("busSimulation") LocalRef<BusSimulation> local) {
        if (io != IO.IN || !simulate) return original.call(group, io, recipe, inputs, simulate);
        BusSimulation cache = local.get();
        if (cache == null) {
            cache = new BusSimulation(inputs, groups);
            local.set(cache);
        }
        var failure = cache.previousFailure(group);
        if (failure != null) return failure;
        var result = original.call(group, io, recipe, inputs, simulate);
        cache.remember(result);
        return result;
    }
}
