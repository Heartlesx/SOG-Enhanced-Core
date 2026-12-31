package net.minecraft.core.registries;

import net.minecraft.core.DefaultedRegistry;
import net.minecraft.core.DefaultedRegistryImpl;
import net.minecraft.world.item.Item;

public class BuiltInRegistries {
    /** Concrete test handle used only by fixtures/tests to register items and bind tags. */
    public static final DefaultedRegistryImpl<Item> IMPL = new DefaultedRegistryImpl<>();
    /** Field descriptor matches real Minecraft: DefaultedRegistry (interface). */
    public static final DefaultedRegistry<Item> f_257033_ = IMPL;
}
