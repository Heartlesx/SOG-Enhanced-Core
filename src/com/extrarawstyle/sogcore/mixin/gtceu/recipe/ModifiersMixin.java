package com.extrarawstyle.sogcore.mixin.gtceu.recipe;

import com.extrarawstyle.sogcore.diagnostics.Diagnostics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "com.gregtechceu.gtceu.common.data.GTRecipeModifiers", remap = false)
abstract class ModifiersMixin {
    @Inject(method = "hatchParallel", at = @At("HEAD"))
    private static void sec$parallel(CallbackInfoReturnable<?> result) {
        Diagnostics.startModifier(false);
    }

    @Inject(method = "batchMode", at = @At("HEAD"))
    private static void sec$batch(CallbackInfoReturnable<?> result) {
        Diagnostics.startModifier(true);
    }

    @Inject(method = {"hatchParallel", "batchMode"}, at = @At("RETURN"))
    private static void sec$end(CallbackInfoReturnable<?> result) {
        Diagnostics.endModifier();
    }
}
