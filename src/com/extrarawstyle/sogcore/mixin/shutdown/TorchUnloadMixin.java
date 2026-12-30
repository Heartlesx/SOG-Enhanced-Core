package com.extrarawstyle.sogcore.mixin.shutdown;

import com.extrarawstyle.sogcore.SOGEnhancedCore;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "torcherino.block.entity.TorcherinoBlockEntity", remap = false)
abstract class TorchUnloadMixin {
    @Inject(method = "lambda$setLevel$1(Lnet/minecraft/world/level/Level;)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void sec$stopNeighborUpdate(CallbackInfo info) {
        if (SOGEnhancedCore.isStopping()) info.cancel();
    }
}
