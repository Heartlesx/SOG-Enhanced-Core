package appeng.api.stacks;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
public final class AEItemKey extends AEKey {
    private final ItemStack stack;
    private AEItemKey(ItemStack stack) { this.stack = stack; }
    public static AEItemKey of(ItemStack stack) {
        return stack == null || stack.m_41619_() ? null : new AEItemKey(stack);
    }
    public ItemStack toStack() { return stack; }
    @Override
    public ResourceLocation getId() {
        return stack == null || stack.m_41619_() ? null : net.minecraft.core.registries.BuiltInRegistries.f_257033_.m_7981_(stack.m_41720_());
    }
}
