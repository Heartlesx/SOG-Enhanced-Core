package com.extrarawstyle.sogcore.multiblock;

import com.gregtechceu.gtceu.api.GTCEuAPI;
import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.pattern.Predicates;
import com.gregtechceu.gtceu.api.pattern.TraceabilityPredicate;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.ContentModifier;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.api.recipe.modifier.ParallelLogic;
import com.gregtechceu.gtceu.api.recipe.modifier.RecipeModifier;
import com.gregtechceu.gtceu.common.data.GTRecipeModifiers;
import com.gregtechceu.gtceu.utils.GTUtil;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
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
        IVProductionMachine.registerAll();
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

    // Shared overclock modifier: unlock perfect (lossless) subtick OC at UV and above, matching
    // GTRecipeModifiers.ELECTRIC_OVERCLOCK's voltage source (getOverclockVoltage) and tier helper.
    static final RecipeModifier UV_PERFECT_OVERCLOCK_SUBTICK = SECMachines::overclockUvPerfectSubtick;

    private static ModifierFunction overclockUvPerfectSubtick(MetaMachine machine, GTRecipe recipe) {
        RecipeModifier oc = isUvPerfectOverclock(machine)
                ? GTRecipeModifiers.OC_PERFECT_SUBTICK
                : GTRecipeModifiers.OC_NON_PERFECT_SUBTICK;
        return oc.getModifier(machine, recipe);
    }

    static boolean isUvPerfectOverclock(MetaMachine machine) {
        long voltage = ((WorkableElectricMultiblockMachine) machine).getOverclockVoltage();
        return GTUtil.getOCTierByVoltage(voltage) >= GTValues.UV;
    }

    // Shared GUI status lines (same keys, colors and order as IVProductionMachine.addDisplayText).
    static void appendOverclockAndParallelLines(WorkableElectricMultiblockMachine machine,
                                                List<Component> textList,
                                                int builtInParallel, int parallelLimit) {
        if (!machine.isFormed()) return;
        boolean lossless = isUvPerfectOverclock(machine);
        textList.add(Component.m_237115_(IV_GUI_PREFIX + (lossless ? "oc.lossless" : "oc.normal"))
                .m_130940_(lossless ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
        textList.add(Component.m_237110_(IV_GUI_PREFIX + "parallel", builtInParallel, parallelLimit)
                .m_130940_(ChatFormatting.AQUA));
        if (!lossless) {
            textList.add(Component.m_237115_(IV_GUI_PREFIX + "oc.hint").m_130940_(ChatFormatting.GRAY));
        }
    }

    private static final String IV_GUI_PREFIX = "sog_enhanced_core.gui.iv_production.";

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
