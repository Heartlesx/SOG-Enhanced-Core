package com.extrarawstyle.sogcore.multiblock;

import com.gregtechceu.gtceu.api.capability.IParallelHatch;
import com.gregtechceu.gtceu.api.data.RotationState;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.pattern.BlockPattern;
import com.gregtechceu.gtceu.api.pattern.FactoryBlockPattern;
import com.gregtechceu.gtceu.api.pattern.Predicates;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.common.data.GTRecipeModifiers;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.common.registry.GTRegistration;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

final class IndustrialBender extends WorkableElectricMultiblockMachine {
    private static final String TOOLTIP_PREFIX = "sog_enhanced_core.machine.sec_industrial_bender.tooltip.";

    private int parallelLimit() {
        int total = 4;
        for (var part : getParts()) {
            if (part instanceof IParallelHatch hatch) total += hatch.getCurrentParallel();
        }
        return total;
    }

    // GTCEu GUI, Jade and TOP read this while idle and the recipe count while active.
    @Override
    public Optional<IParallelHatch> getParallelHatch() {
        return isFormed() ? Optional.of(this::parallelLimit) : Optional.empty();
    }

    private static final ChatFormatting[] COLORS = {
            ChatFormatting.YELLOW, ChatFormatting.GOLD, ChatFormatting.GREEN, ChatFormatting.BLUE,
            ChatFormatting.GRAY, ChatFormatting.BLUE, ChatFormatting.GRAY, ChatFormatting.GRAY,
            ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.DARK_AQUA, ChatFormatting.GRAY,
            ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY
    };

    IndustrialBender(IMachineBlockEntity holder) {
        super(holder);
    }

    static void register() {
        GTRegistration.REGISTRATE.multiblock("sec_industrial_bender", IndustrialBender::new)
                .langValue("工业卷板机")
                .rotationState(RotationState.NON_Y_AXIS)
                .recipeType(GTRecipeTypes.BENDER_RECIPES)
                .recipeModifiers(
                        (machine, recipe) -> ModifierFunction.builder().durationMultiplier(1 / 1.2).build(),
                        (machine, recipe) -> SECMachines.parallel(machine, recipe,
                                ((IndustrialBender) machine).parallelLimit()),
                        GTRecipeModifiers.OC_NON_PERFECT_SUBTICK,
                        (machine, recipe) -> ModifierFunction.builder().eutMultiplier(0.9).build())
                .appearanceBlock(() -> SECMachines.block("reaction_safe_mixing_casing"))
                .tooltipBuilder((stack, tooltip) -> addTooltips(tooltip))
                .pattern(IndustrialBender::createPattern)
                .workableCasingModel(
                        new ResourceLocation("gtceu", "block/casings/gcym/reaction_safe_mixing_casing"),
                        new ResourceLocation("gtceu", "block/machines/bender"))
                .register();
    }

    private static BlockPattern createPattern(MultiblockMachineDefinition definition) {
        FactoryBlockPattern pattern = FactoryBlockPattern.start();
        pattern.aisle("KKKKKKKKKKKKKKKKKKK", "KKKKKKKKKKKKKKKKKKK", "RRRR               ", "RRRR               ",
                "                   ", "                   ", "                   ", "                   ",
                "                   ", "                   ", "                   ", "                   ",
                "                   ");
        pattern.aisle("KKKKKKKKKKKKKKKKKKK", "KKKKKKKKKKKKKKKKKKK", "KKKKO          O   ", "KKKKPOGGGGGGGGOP   ",
                "L L POGGGGGGGGOP   ", "    O          O   ", "    O          O   ", "    O          O   ",
                "    O          O   ", "                   ", "                   ", "                   ",
                "                   ");
        pattern.aisle("KKKKKKKKKKKKKKKKKKK", "KKKKKKKKKKKKKKKKKKK", "KKKKO          OS S", "KKKKPOGGGGGGGGOPS S",
                "L L POGGGGGGGGOPS S", "               AABB", "                BBB", "                S S",
                "    O          OS S", "                BBB", "                   ", "                   ",
                "                   ");
        pattern.aisle("KKKKKKKKKKKKKKKKKKK", "KKKKKKKKKKKKKKKKKKK", "KKKKO          O   ", "KKKK               ",
                "L L                ", "                BBB", "    POLLLLLLLLOPBBB", "    POLLLLLLLLOP  S",
                "    O          O  S", "    B  L  L  L BBBB", "    B  M  M  M B NN", "    RRRRRRRRRRRR   ",
                "                   ");
        pattern.aisle("KKKKKKKKKKKKKKKKKKK", "KKKKKKKKKKKKKKKKKKK", "KKKKO          O   ", "KKKK               ",
                "L L                ", "                BBB", "    POLLLLLLLLOPBBB", "    POLLLLLLLLOPS S",
                "    O          OS S", "    B  L  L  L BBBB", "    B  M  M  M B NN", "    RRRRRRRRRRRR   ",
                "                   ");
        pattern.aisle("KKKKKKKKKKKKKKKKKKK", "KKKKKKKKKKKKKKKKKKK", "KKKKO          O   ", "KKKKPOLLLLLLLLOP   ",
                "L L POLLLLLLLLOP   ", "                BBB", "                BBB", "                  S",
                "    O          O  S", "                BBB", "                 NN", "                 D ",
                "                   ");
        pattern.aisle("KKKKKKKKKKKKKKKKKKK", "KKKKKKKKKKKKKKKKKKK", "KKKKO          OS S", "KKKKPOLLLLLLLLOPS S",
                "L L POLLLLLLLLOPS S", "    O          OBBB", "    O          OBBB", "    O          O  S",
                "    O          O  S", "                BBB", "                 NN", "                   ",
                "                   ");
        pattern.aisle("KKKKKKKKKKKKKKKKKKK", "YYKKKKKKSSSSSKKKKYY", "RRRR    SSCSS      ", "RRRR    SSSSS      ",
                "        BBBBB      ", "                BBB", "                BBB", "                S S",
                "                S S", "                BBB", "                   ", "                   ",
                "                   ");

        return pattern
                .where('C', Predicates.controller(Predicates.blocks(definition.getBlock())))
                .where('S', Predicates.blocks(SECMachines.block("reaction_safe_mixing_casing"))
                    .or(Predicates.abilities(PartAbility.MAINTENANCE).setExactLimit(1))
                    .or(Predicates.abilities(PartAbility.INPUT_ENERGY).setMinGlobalLimited(1).setMaxGlobalLimited(2))
                    .or(Predicates.abilities(PartAbility.PARALLEL_HATCH).setMaxGlobalLimited(2))
                    .or(SECMachines.ports()))
                .where('A', Predicates.blocks(SECMachines.block("assembly_line_casing")))
                .where('B', Predicates.blocks(SECMachines.block("blue_metal_sheet")))
                .where('D', Predicates.blocks(SECMachines.block("red_lamp")))
                .where('G', Predicates.blocks(SECMachines.block("gray_metal_sheet")))
                .where('K', Predicates.blocks(SECMachines.block("black_metal_sheet")))
                .where('L', Predicates.blocks(SECMachines.block("light_gray_metal_sheet")))
                .where('M', Predicates.blocks(SECMachines.block("shock_proof_cutting_casing")))
                .where('N', Predicates.blocks(SECMachines.block("secure_maceration_casing")))
                .where('O', Predicates.blocks(SECMachines.block("solid_machine_casing")))
                .where('P', Predicates.blocks(SECMachines.block("steel_pipe_casing")))
                .where('R', Predicates.blocks(SECMachines.block("red_metal_sheet")))
                .where('Y', Predicates.blocks(SECMachines.block("yellow_stripes_block_a")))
                .where(' ', Predicates.any())
                .build();
    }

    private static void addTooltips(List<Component> tooltip) {
        for (int i = 0; i < COLORS.length; i++) {
            tooltip.add(Component.m_237115_(TOOLTIP_PREFIX + (i + 1)).m_130940_(COLORS[i]));
        }
    }
}
