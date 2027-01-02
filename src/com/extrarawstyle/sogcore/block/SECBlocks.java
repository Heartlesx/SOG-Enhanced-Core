package com.extrarawstyle.sogcore.block;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Static casing blocks used by the new SEC multiblocks. */
public final class SECBlocks {
    public static final String MODID = "sog_enhanced_core";

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);

    public static final RegistryObject<Block> PRECISION_MIXING_DRIVE =
            BLOCKS.register("precision_mixing_drive", FacingCasingBlock::new);
    public static final RegistryObject<Block> HIGH_PRESSURE_FLUID_REGULATOR =
            BLOCKS.register("high_pressure_fluid_regulator", FacingCasingBlock::new);
    public static final RegistryObject<Block> PRECISION_CIRCUIT_PLACEMENT =
            BLOCKS.register("precision_circuit_placement", FacingCasingBlock::new);

    public static final RegistryObject<Item> PRECISION_MIXING_DRIVE_ITEM =
            ITEMS.register("precision_mixing_drive",
                    () -> new BlockItem(PRECISION_MIXING_DRIVE.get(), new Item.Properties()));
    public static final RegistryObject<Item> HIGH_PRESSURE_FLUID_REGULATOR_ITEM =
            ITEMS.register("high_pressure_fluid_regulator",
                    () -> new BlockItem(HIGH_PRESSURE_FLUID_REGULATOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> PRECISION_CIRCUIT_PLACEMENT_ITEM =
            ITEMS.register("precision_circuit_placement",
                    () -> new BlockItem(PRECISION_CIRCUIT_PLACEMENT.get(), new Item.Properties()));

    private SECBlocks() {}

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
        eventBus.addListener(SECBlocks::addCreativeTabItems);
    }

    private static void addCreativeTabItems(BuildCreativeModeTabContentsEvent event) {
        if (new ResourceLocation("minecraft", "building_blocks").equals(event.getTabKey().m_135782_())) {
            event.accept(PRECISION_MIXING_DRIVE_ITEM);
            event.accept(HIGH_PRESSURE_FLUID_REGULATOR_ITEM);
            event.accept(PRECISION_CIRCUIT_PLACEMENT_ITEM);
        }
    }
}
