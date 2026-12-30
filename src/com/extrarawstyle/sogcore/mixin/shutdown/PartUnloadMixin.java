package com.extrarawstyle.sogcore.mixin.shutdown;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.gregtechceu.gtceu.api.machine.multiblock.WorkableMultiblockMachine", remap = false)
abstract class PartUnloadMixin {
    // Unsubscribing can mutate the live list. GT still clears it after this call.
    @WrapOperation(method = "onPartUnload", at = @At(value = "INVOKE",
            target = "Ljava/util/List;forEach(Ljava/util/function/Consumer;)V"))
    private void sec$unsubscribeSnapshot(List<?> subscriptions, Consumer<?> action, Operation<Void> original) {
        original.call(new ArrayList<>(subscriptions), action);
    }
}
