package com.extrarawstyle.sogcore.mixin.circuit;

import appeng.api.stacks.GenericStack;
import com.extrarawstyle.sogcore.circuit.CircuitConversionEngine;
import com.llamalad7.mixinextras.sugar.Local;
import dev.emi.emi.api.recipe.EmiRecipe;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * AE2 pattern encoding EMI handler, processing path only:
 * transferRecipe(menu, recipe, emiRecipe, craft) -> EncodingHelper.encodeProcessingRecipe(menu, inputs, outputs).
 * The crafting path is handled by EncodingHelperCraftingCircuitMixin; the self-cycle reminder for
 * processing is tracked there from the actual selected stacks, so this mixin only converts inputs.
 */
@Pseudo
@Mixin(targets = "appeng.integration.modules.emi.EmiEncodePatternHandler", remap = false)
public abstract class EmiEncodePatternCircuitMixin {
    private static final String TRANSFER_RECIPE =
            "transferRecipe(Lappeng/menu/me/items/PatternEncodingTermMenu;"
                    + "Lnet/minecraft/world/item/crafting/Recipe;Ldev/emi/emi/api/recipe/EmiRecipe;Z)"
                    + "Lappeng/integration/modules/emi/AbstractRecipeHandler$Result;";

    @ModifyArg(method = TRANSFER_RECIPE, index = 1, remap = false,
            at = @At(value = "INVOKE",
                    target = "Lappeng/integration/modules/jeirei/EncodingHelper;encodeProcessingRecipe("
                            + "Lappeng/menu/me/items/PatternEncodingTermMenu;Ljava/util/List;Ljava/util/List;)V"))
    private List<List<GenericStack>> sec$convertProcessingInputs(List<List<GenericStack>> inputs,
                                                                 @Local(argsOnly = true) EmiRecipe recipe) {
        return CircuitConversionEngine.convertProcessing(recipe, inputs).inputs();
    }
}
