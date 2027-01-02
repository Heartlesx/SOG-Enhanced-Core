package com.extrarawstyle.sogcore.item;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.minecraft.world.item.Item;

/** Standalone SEC items (non-block). */
public final class SECItems {
    public static final String MODID = "sog_enhanced_core";

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);

    public static final RegistryObject<Item> PATTERN_BUFFER_SHEARS =
            ITEMS.register("pattern_buffer_shears", PatternBufferShearsItem::new);

    private SECItems() {}

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
        eventBus.addListener(SECItems::addCreativeTabItems);
    }

    private static void addCreativeTabItems(BuildCreativeModeTabContentsEvent event) {
        if (new ResourceLocation("minecraft", "building_blocks").equals(event.getTabKey().m_135782_())) {
            event.accept(PATTERN_BUFFER_SHEARS);
        }
    }
}
