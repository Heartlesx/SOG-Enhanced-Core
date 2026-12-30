package com.extrarawstyle.sogcore.mixin.shutdown;

import com.extrarawstyle.sogcore.SOGEnhancedCore;
import com.lowdragmc.lowdraglib.async.IAsyncLogic;
import com.lowdragmc.lowdraglib.syncdata.blockentity.IAsyncAutoSyncBlockEntity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.lowdragmc.lowdraglib.async.AsyncThreadData", remap = false)
abstract class AutoSyncMixin {
    // Recheck for every entity: a single pass can outlive the entire unload phase.
    @WrapOperation(method = "searchingTask", at = @At(value = "INVOKE",
            target = "Lcom/lowdragmc/lowdraglib/async/IAsyncLogic;asyncTick(J)V"))
    private void sec$stopSync(IAsyncLogic task, long period, Operation<Void> original) {
        if (SOGEnhancedCore.isStopping() && task instanceof IAsyncAutoSyncBlockEntity) return;
        original.call(task, period);
    }
}
