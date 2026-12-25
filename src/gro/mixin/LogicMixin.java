package gro.mixin;

import gro.Diagnostics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "com.gregtechceu.gtceu.api.machine.trait.RecipeLogic", remap = false)
abstract class LogicMixin {
    @Inject(method = "onRecipeFinish", at = @At("HEAD"))
    private void gro$cycleStart(CallbackInfo info) {
        Diagnostics.beginCycle(this);
    }

    @Inject(method = "onRecipeFinish", at = @At(value = "INVOKE",
            target = "Lcom/gregtechceu/gtceu/api/machine/feature/IRecipeLogicMachine;fullModifyRecipe(Lcom/gregtechceu/gtceu/api/recipe/GTRecipe;)Lcom/gregtechceu/gtceu/api/recipe/GTRecipe;"))
    private void gro$modifyStart(CallbackInfo info) {
        Diagnostics.startPhase();
    }

    @Inject(method = "onRecipeFinish", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lcom/gregtechceu/gtceu/api/machine/feature/IRecipeLogicMachine;fullModifyRecipe(Lcom/gregtechceu/gtceu/api/recipe/GTRecipe;)Lcom/gregtechceu/gtceu/api/recipe/GTRecipe;"))
    private void gro$modifyEnd(CallbackInfo info) {
        Diagnostics.endPhase(0);
    }

    @Inject(method = "onRecipeFinish", at = @At(value = "INVOKE",
            target = "Lcom/gregtechceu/gtceu/api/machine/trait/RecipeLogic;checkRecipe(Lcom/gregtechceu/gtceu/api/recipe/GTRecipe;)Lcom/gregtechceu/gtceu/api/recipe/ActionResult;"))
    private void gro$checkStart(CallbackInfo info) {
        Diagnostics.startPhase();
    }

    @Inject(method = "onRecipeFinish", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lcom/gregtechceu/gtceu/api/machine/trait/RecipeLogic;checkRecipe(Lcom/gregtechceu/gtceu/api/recipe/GTRecipe;)Lcom/gregtechceu/gtceu/api/recipe/ActionResult;"))
    private void gro$checkEnd(CallbackInfo info) {
        Diagnostics.endPhase(1);
    }

    @Inject(method = "onRecipeFinish", at = @At(value = "INVOKE",
            target = "Lcom/gregtechceu/gtceu/api/machine/trait/RecipeLogic;setupRecipe(Lcom/gregtechceu/gtceu/api/recipe/GTRecipe;)V"))
    private void gro$setupStart(CallbackInfo info) {
        Diagnostics.startPhase();
    }

    @Inject(method = "onRecipeFinish", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lcom/gregtechceu/gtceu/api/machine/trait/RecipeLogic;setupRecipe(Lcom/gregtechceu/gtceu/api/recipe/GTRecipe;)V"))
    private void gro$setupEnd(CallbackInfo info) {
        Diagnostics.endPhase(2);
    }

    @Inject(method = "onRecipeFinish", at = @At("RETURN"))
    private void gro$cycleEnd(CallbackInfo info) {
        Diagnostics.finish();
    }

    @Inject(method = "searchRecipe", at = @At("HEAD"))
    private void gro$searchStart(CallbackInfoReturnable<?> info) {
        Diagnostics.startSearch();
    }

    @Inject(method = "searchRecipe", at = @At("RETURN"))
    private void gro$searchEnd(CallbackInfoReturnable<?> info) {
        Diagnostics.endSearch();
    }

    @Inject(method = "findAndHandleRecipe", at = @At("HEAD"))
    private void gro$start(CallbackInfo info) {
        Diagnostics.begin(this);
    }

    @Inject(method = "findAndHandleRecipe", at = @At("RETURN"))
    private void gro$finish(CallbackInfo info) {
        Diagnostics.finish();
    }
}
