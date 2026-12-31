package com.extrarawstyle.sogcore.mixin.circuit;

import appeng.api.stacks.GenericStack;
import appeng.integration.modules.jeirei.EncodingHelper;
import appeng.menu.me.items.PatternEncodingTermMenu;
import com.extrarawstyle.sogcore.circuit.CircuitCraftingHelper;
import com.extrarawstyle.sogcore.circuit.CircuitFillNotifier;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Crafting- and processing-pattern paths for EMI fills.
 *
 * <p>AE2's {@code EncodingHelper.encodeCraftingRecipe} ignores its third argument (the EMI GUI
 * ingredients) whenever it receives a non-null recipe: it calls
 * {@code CraftingRecipeUtil.ensure3by3CraftingMatrix(recipe)} itself and picks a stack per cell
 * from ME storage priorities. This mixin targets that actual call result with MixinExtras
 * {@code @ModifyExpressionValue} (not a STORE local index), delegates all logic to the plain
 * {@link CircuitCraftingHelper}, and observes the final selected stack passed to
 * {@code NonNullList.set} in the recipe branch so the self-cycle reminder fires only when the
 * actual selection equals the recipe product.</p>
 *
 * <p>The processing path is tracked without reading the stale FakeSlot contents:
 * {@code encodeProcessingRecipe} HEAD records the passed-in outputs, the two calls to
 * {@code encodeBestMatchingStacksIntoSlots} are counted at HEAD so only the first (input) call
 * counts, and {@code addOrMerge}'s actual selected GenericStack argument is observed. At RETURN
 * one reminder fires only when the selected input universal circuit matches a passed-in output
 * universal circuit. All state lives in the ordinary class {@link CircuitFillNotifier} and only
 * activates for the two EMI callers with the preference enabled.</p>
 */
@Pseudo
@Mixin(value = EncodingHelper.class, remap = false)
public abstract class EncodingHelperCraftingCircuitMixin {
    @Inject(method = "encodeCraftingRecipe", at = @At("HEAD"), remap = false)
    private static void sec$resetCircuitCraftingFill(CallbackInfo ci) {
        CircuitCraftingHelper.resetFill();
    }

    @ModifyExpressionValue(method = "encodeCraftingRecipe", remap = false,
            at = @At(value = "INVOKE",
                    target = "Lappeng/util/CraftingRecipeUtil;ensure3by3CraftingMatrix("
                            + "Lnet/minecraft/world/item/crafting/Recipe;)Lnet/minecraft/core/NonNullList;"))
    private static NonNullList<Ingredient> sec$convertCraftingGrid(NonNullList<Ingredient> grid,
                                                                    @Local(argsOnly = true) Recipe<?> recipe) {
        return CircuitCraftingHelper.convertGrid(grid, recipe);
    }

    @ModifyArg(method = "encodeCraftingRecipe", remap = false, index = 1,
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/core/NonNullList;set(ILjava/lang/Object;)Ljava/lang/Object;",
                    ordinal = 0))
    private static Object sec$observeSelectedCraftingStack(Object stack,
                                                            @Local(argsOnly = true) Recipe<?> recipe) {
        CircuitCraftingHelper.noteSelectedStack(stack, recipe);
        return stack;
    }

    @Inject(method = "encodeProcessingRecipe", at = @At("HEAD"), remap = false)
    private static void sec$beginProcessingFill(PatternEncodingTermMenu menu,
                                                List<List<GenericStack>> inputs,
                                                List<GenericStack> outputs,
                                                CallbackInfo ci) {
        CircuitFillNotifier.beginProcessing(outputs);
    }

    @Inject(method = "encodeBestMatchingStacksIntoSlots", at = @At("HEAD"), remap = false)
    private static void sec$countBestMatchingCall(CallbackInfo ci) {
        CircuitFillNotifier.noteBestMatchingCall();
    }

    @ModifyArg(method = "encodeBestMatchingStacksIntoSlots", index = 1, remap = false,
            at = @At(value = "INVOKE",
                    target = "Lappeng/integration/modules/jeirei/EncodingHelper;addOrMerge("
                            + "Ljava/util/List;Lappeng/api/stacks/GenericStack;)V"))
    private static GenericStack sec$observeSelectedProcessingStack(GenericStack stack) {
        CircuitFillNotifier.noteSelectedInput(stack);
        return stack;
    }

    @Inject(method = "encodeProcessingRecipe", at = @At("RETURN"), remap = false)
    private static void sec$finishProcessingFill(CallbackInfo ci) {
        CircuitFillNotifier.finishProcessing();
    }
}
