package com.extrarawstyle.sogcore.mixin.gtceu.ae2;

import com.gregtechceu.gtceu.integration.ae2.machine.MEOutputHatchPartMachine;
import com.gregtechceu.gtceu.integration.ae2.utils.KeyStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = MEOutputHatchPartMachine.class, remap = false)
public interface OutputHatchAccessor {
    @Accessor("internalBuffer")
    KeyStorage sec$fluidOutputBuffer();
}
