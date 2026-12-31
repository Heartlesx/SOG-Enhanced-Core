package net.minecraft.world.item;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ItemLike;

import java.util.stream.Stream;

public class ItemStack {
    public static final ItemStack f_41583_ = new ItemStack((ItemLike) null, 0, null);
    private final Item item;
    private final int count;
    private final CompoundTag tag;

    public ItemStack(ItemLike item) { this((Item) item, 1, null); }
    public ItemStack(ItemLike item, int count) { this((Item) item, count, null); }
    public ItemStack(Item item) { this(item, 1, null); }
    public ItemStack(Item item, int count) { this(item, count, null); }
    public ItemStack(Item item, CompoundTag tag) { this(item, 1, tag); }
    public ItemStack(ItemLike item, CompoundTag tag) { this((Item) item, 1, tag); }
    public ItemStack(ItemLike item, int count, CompoundTag tag) { this((Item) item, count, tag); }
    public ItemStack(Item item, int count, CompoundTag tag) {
        this.item = item;
        this.count = count;
        this.tag = tag;
    }

    public boolean m_41619_() { return item == null || Items.f_41852_.id().equals(item.id()); }
    public Item m_41720_() { return item; }
    public CompoundTag m_41783_() { return tag; }
    public Stream<TagKey<Item>> m_204131_() {
        return item == null ? Stream.empty() : item.sec$tags.stream();
    }
    public int getCount() { return count; }
}
