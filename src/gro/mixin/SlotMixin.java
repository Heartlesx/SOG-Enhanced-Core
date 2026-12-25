package gro.mixin;

import gro.InputSlot;
import com.gregtechceu.gtceu.integration.ae2.machine.MEPatternBufferPartMachine.InternalSlot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

@Pseudo
@Mixin(targets = "com.gregtechceu.gtceu.integration.ae2.machine.trait.InternalSlotRecipeHandler$SlotItemRecipeHandler", remap = false)
abstract class SlotMixin implements InputSlot {
    @Shadow(remap = false) @Final private InternalSlot slot;

    @Override
    public boolean gro$empty() {
        return slot.isItemEmpty();
    }
}
