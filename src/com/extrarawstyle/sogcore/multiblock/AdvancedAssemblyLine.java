package com.extrarawstyle.sogcore.multiblock;

import java.util.List;

import com.gregtechceu.gtceu.api.data.RotationState;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.pattern.BlockPattern;
import com.gregtechceu.gtceu.api.pattern.FactoryBlockPattern;
import com.gregtechceu.gtceu.api.pattern.Predicates;
import com.gregtechceu.gtceu.api.pattern.TraceabilityPredicate;
import com.gregtechceu.gtceu.common.data.GTRecipeModifiers;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.common.registry.GTRegistration;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

final class AdvancedAssemblyLine {
    private static final String TOOLTIP_PREFIX = "sog_enhanced_core.machine.sec_advanced_assembly_line.tooltip.";
    private static final ChatFormatting[] TOOLTIP_COLORS = {
            ChatFormatting.YELLOW, ChatFormatting.GOLD, ChatFormatting.GREEN, ChatFormatting.DARK_AQUA,
            ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.BLUE, ChatFormatting.GRAY,
            ChatFormatting.GRAY, ChatFormatting.YELLOW, ChatFormatting.GRAY, ChatFormatting.GRAY,
            ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY
    };

    private AdvancedAssemblyLine() {}

    static void register() {
        GTRegistration.REGISTRATE.multiblock(
                        "sec_advanced_assembly_line", WorkableElectricMultiblockMachine::new)
                .langValue("进阶装配线")
                .rotationState(RotationState.ALL)
                .recipeType(GTRecipeTypes.ASSEMBLY_LINE_RECIPES)
                .recipeModifiers(GTRecipeModifiers.PARALLEL_HATCH, GTRecipeModifiers.OC_NON_PERFECT)
                .appearanceBlock(() -> SECMachines.block("clean_machine_casing"))
                .tooltipBuilder((stack, tooltip) -> addTooltips(tooltip))
                .pattern(AdvancedAssemblyLine::createPattern)
                .workableCasingModel(
                        new ResourceLocation("gtceu", "block/casings/solid/machine_casing_clean_stainless_steel"),
                        new ResourceLocation("gtceu", "block/multiblock/assembly_line"))
                .register();
    }

    private static BlockPattern createPattern(MultiblockMachineDefinition definition) {
        FactoryBlockPattern pattern = FactoryBlockPattern.start();
        pattern.aisle("FSRSSSRSSSRSF", "F           F", "F           F", "F           F",
                "F   S   S   F", "F   G   G   F", "FFFFFF FFFFFF", "F           F",
                "FFFFFFFFFFFFF");
        pattern.aisle("FSRSSSRSSSRSF", "  FBBFRFBBF  ", "             ", "             ", "             ",
                "             ", "             ", "             ", "  LL  L  LL  ");
        pattern.aisle("FSRSSSRSSSRSF", "  FBBFRFBBF  ", "             ", "             ", "             ",
                "             ", "             ", "             ", "  LL  L  LL  ");
        pattern.aisle("FSRSSSRSSSRSF", "SSFBBFRFBBFSS", "SA         AS", "SS         SS", "             ",
                "             ", "             ", "             ", "  LL  L  LL  ");
        pattern.aisle("FSRSSSRSSSRSF", "FSFBBF FBBFSF", "FA         AF", "FS         SF", "F   S   S   F",
                "F   G   G   F", "FFFFFF FFFFFF", "F           F", "FFFFFFFFFFFFF");
        pattern.aisle("FSRSSSRSSSRSF", "SSFBBFRFBBFSS", "SA         AS", "SS         SS", "             ",
                "             ", "             ", "             ", "  LL  L  LL  ");
        pattern.aisle("FSRSSSRSSSRSF", "SSFBBFRFBBFSS", "SA         AS", "SS         SS", "             ",
                "             ", "             ", "             ", "  LL  L  LL  ");
        pattern.aisle("FSRSSSRSSSRSF", "  FBBFRFBBF  ", "             ", "             ", "             ",
                "             ", "             ", "             ", "  LL  L  LL  ");
        pattern.aisle("FSRSSSRSSSRSF", "  FBBFRFBBF  ", "             ", "             ", "             ",
                "             ", "             ", "             ", "  LL  L  LL  ");
        pattern.aisle("FSRSSSRSSSRSF", "FSFBBF FBBFSF", "FA         AF", "FS         SF", "F   S   S   F",
                "F   G   G   F", "FFFFFF FFFFFF", "F           F", "FFFFFFFFFFFFF");
        pattern.aisle("FSRSSSRSSSRSF", "SSFBBFRFBBFSS", "SA         AS", "SS         SS", "             ",
                "             ", "             ", "             ", "  LL  L  LL  ");
        pattern.aisle("FSRSSSRSSSRSF", "SSFBBFRFBBFSS", "SA         AS", "SS         SS", "             ",
                "             ", "             ", "             ", "  LL  L  LL  ");
        pattern.aisle("FSRSSSRSSSRSF", "SSFBBFRFBBFSS", "SA         AS", "SS         SS", "             ",
                "             ", "             ", "             ", "  LL  L  LL  ");
        pattern.aisle("FSRSSSRSSSRSF", "  FBBFRFBBF  ", "             ", "             ", "             ",
                "             ", "             ", "             ", "  LL  L  LL  ");
        pattern.aisle("FSRSSSRSSSRSF", "F    SSS    F", "F    SCS    F", "F           F", "F   S   S   F",
                "F   G   G   F", "FFFFFF FFFFFF", "F           F", "FFFFFFFFFFFFF");

        TraceabilityPredicate serviceCasings = Predicates.blocks(SECMachines.block("clean_machine_casing"))
                .or(Predicates.abilities(PartAbility.MAINTENANCE).setExactLimit(1))
                .or(Predicates.abilities(PartAbility.INPUT_ENERGY).setMinGlobalLimited(1).setMaxGlobalLimited(2))
                .or(Predicates.blocks(
                        SECMachines.block("iv_parallel_hatch"),
                        SECMachines.block("luv_parallel_hatch"),
                        SECMachines.block("zpm_parallel_hatch")).setMaxGlobalLimited(1))
                .or(SECMachines.ports());

        return pattern
                .where('C', Predicates.controller(Predicates.blocks(definition.getBlock())))
                .where('S', serviceCasings)
                .where('F', Predicates.blocks(SECMachines.block("steel_pipe_casing")))
                .where('G', Predicates.blocks(SECMachines.block("steel_gearbox")))
                .where('B', Predicates.blocks(SECMachines.block("assembly_line_unit")))
                .where('A', Predicates.blocks(SECMachines.block("assembly_line_casing")))
                .where('R', Predicates.blocks(SECMachines.block("assembly_line_grating")))
                .where('L', Predicates.blocks(SECMachines.block("laminated_glass")))
                .where(' ', Predicates.any())
                .build();
    }

    private static void addTooltips(List<Component> tooltip) {
        for (int line = 1; line <= TOOLTIP_COLORS.length; line++) {
            tooltip.add(Component.m_237115_(TOOLTIP_PREFIX + line).m_130940_(TOOLTIP_COLORS[line - 1]));
        }
    }
}
