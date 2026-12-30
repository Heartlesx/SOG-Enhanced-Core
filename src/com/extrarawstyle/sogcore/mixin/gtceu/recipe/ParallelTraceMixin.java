package com.extrarawstyle.sogcore.mixin.gtceu.recipe;

import com.extrarawstyle.sogcore.gtceu.recipe.WireParallel;
import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine;
import com.gregtechceu.gtceu.api.recipe.RecipeHelper;
import com.gregtechceu.gtceu.api.recipe.content.ContentModifier;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "com.gregtechceu.gtceu.api.recipe.modifier.ParallelLogic", remap = false)
abstract class ParallelTraceMixin {
    @Inject(method = {"getParallelAmount", "getParallelAmountWithoutEU"},
            at = {@At(value = "RETURN", ordinal = 2), @At(value = "RETURN", ordinal = 3)},
            require = 4, cancellable = true)
    private static void sec$wireParallel(MetaMachine machine, GTRecipe recipe, int limit,
            CallbackInfoReturnable<Integer> result) {
        if (!"gtceu:large_wiremill".equals(machine.getDefinition().getId().toString())) return;
        int proposed = result.getReturnValueI();
        IRecipeLogicMachine holder = (IRecipeLogicMachine) machine;
        int verified = WireParallel.largest(proposed, count ->
                RecipeHelper.matchRecipe(holder, recipe.copy(ContentModifier.multiplier(count), false)).isSuccess());
        if (verified != proposed) result.setReturnValue(verified);
    }
}
