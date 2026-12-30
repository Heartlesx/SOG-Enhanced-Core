package com.extrarawstyle.sogcore.mixin.gtceu.recipe;

import com.extrarawstyle.sogcore.gtceu.recipe.Inputs;
import java.util.Iterator;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "com.gregtechceu.gtceu.api.recipe.lookup.GTRecipeLookup", remap = false)
abstract class LookupMixin {
    // The first List iterator walks handlers, the second walks compressed ingredients.
    @Redirect(method = "fromHolder", at = @At(value = "INVOKE",
            target = "Ljava/util/List;iterator()Ljava/util/Iterator;", ordinal = 0))
    private Iterator<?> sec$handlers(List<?> original) {
        return Inputs.candidates(original).iterator();
    }
}
