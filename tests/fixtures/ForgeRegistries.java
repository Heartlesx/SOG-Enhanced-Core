package net.minecraftforge.registries;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

public class ForgeRegistries {
    /** 测试用：往物品注册表里塞假物品。 */
    public static final List<Item> sec$items = new ArrayList<>();

    public static final IForgeRegistry<Item> ITEMS = new IForgeRegistry<Item>() {
        @Override
        public ResourceLocation getKey(Item value) {
            return value == null ? null : value.id();
        }

        @Override
        public Iterator<Item> iterator() {
            return sec$items.iterator();
        }
    };
}
