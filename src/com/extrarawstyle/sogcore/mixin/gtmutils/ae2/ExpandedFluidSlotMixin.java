package com.extrarawstyle.sogcore.mixin.gtmutils.ae2;

import com.extrarawstyle.sogcore.gtceu.recipe.InputSlot;
import net.neganote.gtutilities.integration.ae2.machine.ExpandedPatternBufferPartMachine.InternalSlot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

@Pseudo
@Mixin(targets = "net.neganote.gtutilities.integration.ae2.machine.trait.ExpandedInternalSlotRecipeHandler$SlotFluidRecipeHandler", remap = false)
abstract class ExpandedFluidSlotMixin implements InputSlot {
    @Shadow(remap = false) @Final private InternalSlot slot;

    @Override
    public boolean sec$empty() {
        return slot.isFluidEmpty();
    }
}
