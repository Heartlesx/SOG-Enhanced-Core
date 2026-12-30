package com.extrarawstyle.sogcore.mixin.gtceu.ae2;

import appeng.api.stacks.AEFluidKey;
import com.extrarawstyle.sogcore.gtceu.ae2.FluidOutputBuffer;
import com.gregtechceu.gtceu.integration.ae2.machine.MEOutputHatchPartMachine;
import com.gregtechceu.gtceu.integration.ae2.utils.KeyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "com.gregtechceu.gtceu.integration.ae2.machine.MEOutputHatchPartMachine$FluidStorageDelegate", remap = false)
abstract class FluidOutputMixin {
    @Shadow @Final private MEOutputHatchPartMachine this$0;

    @Inject(method = "fill(Lnet/minecraftforge/fluids/FluidStack;Lnet/minecraftforge/fluids/capability/IFluidHandler$FluidAction;)I",
            at = @At("HEAD"), cancellable = true)
    private void sec$fillFluidOutput(FluidStack stack, FluidAction action, CallbackInfoReturnable<Integer> result) {
        if (stack.isEmpty()) {
            result.setReturnValue(0);
            return;
        }
        KeyStorage buffer = ((OutputHatchAccessor) this$0).sec$fluidOutputBuffer();
        AEFluidKey key = AEFluidKey.of(stack.getFluid(), stack.getTag());
        boolean execute = action.execute();
        int accepted = FluidOutputBuffer.fill(buffer.storage, key, stack.getAmount(), execute);
        if (execute && accepted > 0) buffer.onChanged();
        result.setReturnValue(accepted);
    }
}
