package gro.mixin;

import gro.InputSlot;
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
    public boolean gro$empty() {
        return slot.isFluidEmpty();
    }
}
