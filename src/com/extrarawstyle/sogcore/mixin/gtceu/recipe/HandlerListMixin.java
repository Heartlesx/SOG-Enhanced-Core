package com.extrarawstyle.sogcore.mixin.gtceu.recipe;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeHandler;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.extrarawstyle.sogcore.gtceu.recipe.Inputs;
import com.extrarawstyle.sogcore.gtceu.recipe.ProxyTarget;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "com.gregtechceu.gtceu.api.machine.trait.RecipeHandlerList", remap = false)
abstract class HandlerListMixin {
    // The caller copies the returned remainder before passing it to the next handler.
    @Redirect(method = "handleRecipe", at = @At(value = "INVOKE",
            target = "Lcom/gregtechceu/gtceu/api/capability/recipe/IRecipeHandler;handleRecipe("
                    + "Lcom/gregtechceu/gtceu/api/capability/recipe/IO;"
                    + "Lcom/gregtechceu/gtceu/api/recipe/GTRecipe;Ljava/util/List;Z)Ljava/util/List;"))
    private <T> List<T> sec$handle(IRecipeHandler<T> handler, IO io, GTRecipe recipe,
                                  List<T> remaining, boolean simulate) {
        if (io == IO.IN) {
            Object target = handler instanceof ProxyTarget proxy ? proxy.sec$inventory() : handler;
            if (Inputs.empty(target)) return remaining;
        }
        return handler.handleRecipe(io, recipe, remaining, simulate);
    }
}
