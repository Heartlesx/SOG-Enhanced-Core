package com.extrarawstyle.sogcore.multiblock;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.data.RotationState;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.multiblock.CoilWorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.pattern.BlockPattern;
import com.gregtechceu.gtceu.api.pattern.FactoryBlockPattern;
import com.gregtechceu.gtceu.api.pattern.Predicates;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.common.data.GCYMRecipeTypes;
import com.gregtechceu.gtceu.common.data.GTRecipeModifiers;
import com.gregtechceu.gtceu.common.registry.GTRegistration;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

final class MassSmeltingCluster {
    private static final String TOOLTIP_PREFIX = "sog_enhanced_core.machine.sec_mass_smelting_cluster.tooltip.";

    private static final int[] PARALLELS = {1, 2, 4, 16, 64, 256, 1024, 2048};

    private MassSmeltingCluster() {}

    static void register() {
        GTRegistration.REGISTRATE.multiblock("sec_mass_smelting_cluster", CoilWorkableElectricMultiblockMachine::new)
                .langValue("大规模冶炼集群")
                .rotationState(RotationState.NON_Y_AXIS)
                .recipeType(GCYMRecipeTypes.ALLOY_BLAST_RECIPES)
                .recipeModifiers(
                        (machine, recipe) -> {
                            int index = ((CoilWorkableElectricMultiblockMachine) machine).getTier() - GTValues.EV;
                            if (index < 0) return ModifierFunction.NULL;
                            int limit = PARALLELS[Math.min(index, PARALLELS.length - 1)];
                            return SECMachines.parallel(machine, recipe, limit);
                        },
                        GTRecipeModifiers::ebfOverclock,
                        (machine, recipe) -> ModifierFunction.builder()
                                .eutMultiplier(0.8).durationMultiplier(2.0 / 3).build())
                .appearanceBlock(() -> SECMachines.block("high_temperature_smelting_casing"))
                .tooltipBuilder((stack, tooltip) -> addTooltips(tooltip))
                .pattern(MassSmeltingCluster::createPattern)
                .workableCasingModel(
                        new ResourceLocation("gtceu", "block/casings/gcym/high_temperature_smelting_casing"),
                        new ResourceLocation("gtceu", "block/multiblock/gcym/blast_alloy_smelter"))
                .register();
    }

    private static BlockPattern createPattern(MultiblockMachineDefinition definition) {
        FactoryBlockPattern pattern = FactoryBlockPattern.start();
        pattern.aisle("###WWW###", "###SSS###", "###TTT###", "###WRW###",
                "###WRW###", "###WWW###", "###WVW###", "###TTT###",
                "#########", "#########", "#########", "#########",
                "#########");
        pattern.aisle("###WWW###", "###SSS###", "###TTT###", "###RRR###",
                "###RRR###", "###WWW###", "###VVV###", "###TPT###",
                "####P####", "####P####", "#########", "#########",
                "#########");
        pattern.aisle("###WWW###", "###SSS###", "#########", "#########",
                "#########", "#########", "#########", "#########",
                "#########", "####P####", "####W####", "#########",
                "#########");
        pattern.aisle("WWWWWWWWW", "SSSSSSSSS", "TT#WWW#TT", "WR#RRR#RW",
                "WR#RRR#RW", "WW#RRR#WW", "WV#WWW#VW", "TT#TRT#TT",
                "###TRT###", "###TRT###", "###WWW###", "###RRR###",
                "###WWW###");
        pattern.aisle("WWWWWWWWW", "SSSSSSSSS", "TT#W#W#TT", "RR#R#R#RR",
                "RR#R#R#RR", "WW#R#R#WW", "VV#W#W#VV", "TP#R#R#PT",
                "#P#R#R#P#", "#PPR#RPP#", "##WW#WW##", "###R#R###",
                "###WMW###");
        pattern.aisle("WWWWWWWWW", "SSSSSSSSS", "TT#WWW#TT", "WR#RRR#RW",
                "WR#RRR#RW", "WW#RRR#WW", "WV#WWW#VW", "TT#TRT#TT",
                "###TRT###", "###TRT###", "###WWW###", "###RRR###",
                "###WWW###");
        pattern.aisle("###WWW###", "###SSS###", "#########", "#########",
                "#########", "#########", "#########", "#########",
                "#########", "####P####", "####W####", "#########",
                "#########");
        pattern.aisle("###WWW###", "###SSS###", "###TTT###", "###RRR###",
                "###RRR###", "###WWW###", "###VVV###", "###TPT###",
                "####P####", "####P####", "#########", "#########",
                "#########");
        pattern.aisle("###WWW###", "###SCS###", "###TTT###", "###WRW###",
                "###WRW###", "###WWW###", "###WVW###", "###TTT###",
                "#########", "#########", "#########", "#########",
                "#########");

        return pattern
                .where('C', Predicates.controller(Predicates.blocks(definition.getBlock())))
                .where('M', Predicates.abilities(PartAbility.MUFFLER))
                .where('W', Predicates.blocks(SECMachines.block("robust_machine_casing"))
                    .or(Predicates.abilities(PartAbility.INPUT_ENERGY).setMinGlobalLimited(1))
                    .or(Predicates.abilities(PartAbility.MAINTENANCE))
                    .or(SECMachines.ports()))
                .where('R', Predicates.heatingCoils())
                .where('T', Predicates.blocks(SECMachines.block("stable_machine_casing")))
                .where('P', Predicates.blocks(SECMachines.block("tungstensteel_pipe_casing")))
                .where('S', Predicates.blocks(SECMachines.block("high_temperature_smelting_casing")))
                .where('V', Predicates.blocks(SECMachines.block("computer_heat_vent")))
                .where('#', Predicates.any())
                .build();
    }

    private static void addTooltips(List<Component> tooltip) {
        addLines(tooltip, 1, 4);
        if (Widget.isShiftDown()) addLines(tooltip, 5, 8);
        else addLines(tooltip, 9, 9);
        if (Widget.isCtrlDown()) addLines(tooltip, 10, 13);
        else addLines(tooltip, 14, 14);
        addLines(tooltip, 15, 18);
    }

    private static void addLines(List<Component> tooltip, int first, int last) {
        for (int line = first; line <= last; line++) {
            tooltip.add(Component.m_237115_(TOOLTIP_PREFIX + line));
        }
    }
}
