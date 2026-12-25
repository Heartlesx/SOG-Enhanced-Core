package com.extrarawstyle.sogcore.mixin.gtceu.recipe;

import com.extrarawstyle.sogcore.diagnostics.Diagnostics;
import com.extrarawstyle.sogcore.gtceu.recipe.Inputs;
import java.util.Iterator;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "com.gregtechceu.gtceu.api.recipe.lookup.GTRecipeLookup", remap = false)
abstract class LookupMixin {
    // The first List iterator walks handlers, the second walks compressed ingredients.
    @Redirect(method = "fromHolder", at = @At(value = "INVOKE",
            target = "Ljava/util/List;iterator()Ljava/util/Iterator;", ordinal = 0))
    private Iterator<?> sec$handlers(List<?> original) {
        List<?> filtered = Inputs.candidates(original);
        Diagnostics.handlers(original.size(), filtered.size());
        return filtered.iterator();
    }

    @Inject(method = "fromHolder", at = @At("RETURN"))
    private void sec$inputs(CallbackInfoReturnable<List<?>> result) {
        Diagnostics.inputs(result.getReturnValue().size());
    }

    // Pass the index through without allocating a callback on every recursive step.
    @ModifyVariable(method = "recurseIngredientTreeFindRecipe(Ljava/util/List;"
            + "Lcom/gregtechceu/gtceu/api/recipe/lookup/Branch;Ljava/util/function/Predicate;"
            + "IILjava/util/BitSet;)Lcom/gregtechceu/gtceu/api/recipe/GTRecipe;",
            at = @At("HEAD"), argsOnly = true, index = 4)
    private int sec$visit(int index) {
        Diagnostics.visit();
        return index;
    }
}
