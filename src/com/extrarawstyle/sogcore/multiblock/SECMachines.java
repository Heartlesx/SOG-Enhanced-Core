package com.extrarawstyle.sogcore.multiblock;

import com.gregtechceu.gtceu.api.GTCEuAPI;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.pattern.Predicates;
import com.gregtechceu.gtceu.api.pattern.TraceabilityPredicate;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.ContentModifier;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.api.recipe.modifier.ParallelLogic;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;

public final class SECMachines {
    private SECMachines() {}

    public static void register(GTCEuAPI.RegisterEvent<ResourceLocation, MachineDefinition> event) {
        // MachineBuilder.register() writes to MACHINES before GTCEu freezes it.
        AdvancedAssemblyLine.register();
        MegaChemicalBath.register();
        MassSmeltingCluster.register();
        IndustrialBender.register();
        AdvancedIndustrialLaserEngraver.register();
    }

    static Block block(String path) {
        return ForgeRegistries.BLOCKS.getValue(new ResourceLocation("gtceu", path));
    }

    static TraceabilityPredicate ports() {
        TraceabilityPredicate ports = Predicates.abilities(PartAbility.IMPORT_ITEMS, PartAbility.EXPORT_ITEMS,
                PartAbility.IMPORT_FLUIDS, PartAbility.EXPORT_FLUIDS);
        for (String id : new String[]{"gtceu:me_pattern_buffer", "gtmutils:expanded_me_pattern_buffer"}) {
            ResourceLocation key = new ResourceLocation(id);
            if (ForgeRegistries.BLOCKS.containsKey(key)) {
                ports = ports.or(Predicates.blocks(ForgeRegistries.BLOCKS.getValue(key)));
            }
        }
        return ports;
    }

    static ModifierFunction parallel(MetaMachine machine, GTRecipe recipe, int limit) {
        int count = ParallelLogic.getParallelAmount(machine, recipe, limit);
        if (count < 1) return ModifierFunction.NULL;
        if (count == 1) return ModifierFunction.IDENTITY;
        return ModifierFunction.builder()
                .modifyAllContents(ContentModifier.multiplier(count))
                .eutMultiplier(count)
                .parallels(count)
                .build();
    }
}
