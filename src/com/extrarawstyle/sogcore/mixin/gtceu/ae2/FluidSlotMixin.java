package com.extrarawstyle.sogcore.mixin.gtceu.ae2;

import com.extrarawstyle.sogcore.gtceu.recipe.InputSlot;
import com.gregtechceu.gtceu.integration.ae2.machine.MEPatternBufferPartMachine.InternalSlot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

@Pseudo
@Mixin(targets = "com.gregtechceu.gtceu.integration.ae2.machine.trait.InternalSlotRecipeHandler$SlotFluidRecipeHandler", remap = false)
abstract class FluidSlotMixin implements InputSlot {
    @Shadow(remap = false) @Final private InternalSlot slot;

    @Override
    public boolean sec$empty() {
        return slot.isFluidEmpty();
    }
}
