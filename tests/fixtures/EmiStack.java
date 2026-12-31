package dev.emi.emi.api.stack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import java.util.ArrayList;
import java.util.List;
public class EmiStack implements EmiIngredient {
    private final Object key;
    private final ItemStack stack;
    private EmiStack(Object key, ItemStack stack) {
        this.key = key;
        this.stack = stack;
    }
    public static EmiStack of(ItemStack stack) {
        return new EmiStack(stack == null ? null : stack.m_41720_(), stack);
    }
    public static EmiStack of(Fluid fluid) {
        return new EmiStack(fluid, null);
    }
    public Object getKey() { return key; }
    public ResourceLocation getId() {
        if (stack == null || stack.m_41619_()) return null;
        return stack.m_41720_().id();
    }
    public boolean isEqual(EmiStack other) {
        if (other == null || this.key == null || other.key == null) return false;
        if (this.key instanceof Fluid || other.key instanceof Fluid) return this.key == other.key;
        return this.stack != null && other.stack != null
                && this.stack.m_41720_() == other.stack.m_41720_()
                && (this.stack.m_41783_() == null) == (other.stack.m_41783_() == null);
    }
    public List<EmiStack> getEmiStacks() {
        List<EmiStack> stacks = new ArrayList<>();
        stacks.add(this);
        return stacks;
    }
}
