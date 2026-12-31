package net.minecraft.world.item.crafting;
import net.minecraft.world.level.ItemLike;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
public class Ingredient {
    public interface Value {}
    public static final class TagValue implements Value {
        private final TagKey<Item> tag;
        public TagValue(TagKey<Item> tag) { this.tag = tag; }
    }
    public static final class ItemValue implements Value {
        private final ItemStack stack;
        public ItemValue(ItemStack stack) { this.stack = stack; }
    }
    private final Value[] values;
    private final ItemStack[] stacks;
    public Ingredient() { this(new Value[0], new ItemStack[0]); }
    public Ingredient(Value[] values, ItemStack[] stacks) {
        this.values = values;
        this.stacks = stacks;
    }
    public static Ingredient tag(TagKey<Item> tag, ItemStack... stacks) {
        return new Ingredient(new Value[]{new TagValue(tag)}, stacks);
    }
    public static Ingredient item(ItemStack... stacks) {
        Value[] values = new Value[stacks.length];
        for (int i = 0; i < stacks.length; i++) values[i] = new ItemValue(stacks[i]);
        return new Ingredient(values, stacks);
    }
    public static Ingredient m_43929_(ItemLike... items) {
        ItemStack[] stacks = new ItemStack[items.length];
        Value[] values = new Value[items.length];
        for (int i = 0; i < items.length; i++) {
            Item item = (Item) items[i];
            stacks[i] = new ItemStack(item);
            values[i] = new ItemValue(stacks[i]);
        }
        return new Ingredient(values, stacks);
    }
    public ItemStack[] m_43908_() { return stacks; }
    public boolean m_43947_() {
        return values == null || values.length == 0 || stacks == null || stacks.length == 0;
    }
    public boolean test(ItemStack stack) {
        if (stack == null || stack.m_41619_()) return false;
        for (Value value : values) {
            if (value instanceof TagValue tagValue) {
                if (stacks != null) {
                    for (ItemStack allowed : stacks) {
                        if (allowed != null && allowed.m_41720_() == stack.m_41720_()) return true;
                    }
                }
            } else if (value instanceof ItemValue itemValue) {
                if (itemValue.stack.m_41720_() == stack.m_41720_()) return true;
            }
        }
        return false;
    }
    public boolean test(Object stack) { return test((ItemStack) stack); }
}
