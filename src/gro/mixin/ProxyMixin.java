package gro.mixin;

import com.gregtechceu.gtceu.api.machine.trait.IRecipeHandlerTrait;
import gro.ProxyTarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

@Pseudo
@Mixin(targets = {
        "com.gregtechceu.gtceu.integration.ae2.machine.trait.ProxySlotRecipeHandler$ProxyItemRecipeHandler",
        "com.gregtechceu.gtceu.integration.ae2.machine.trait.ProxySlotRecipeHandler$ProxyFluidRecipeHandler",
        "net.neganote.gtutilities.integration.ae2.machine.trait.ExpandedProxySlotRecipeHandler$ProxyItemRecipeHandler",
        "net.neganote.gtutilities.integration.ae2.machine.trait.ExpandedProxySlotRecipeHandler$ProxyFluidRecipeHandler"
}, remap = false)
abstract class ProxyMixin implements ProxyTarget {
    @Shadow(remap = false) public abstract IRecipeHandlerTrait<?> getProxy();

    @Override
    public Object gro$inventory() {
        return getProxy();
    }
}
