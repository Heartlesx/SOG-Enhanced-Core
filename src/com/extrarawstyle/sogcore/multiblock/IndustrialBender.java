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
import com.gregtechceu.gtceu.api.pattern.TraceabilityPredicate;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.common.registry.GTRegistration;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

final class IndustrialBender extends WorkableElectricMultiblockMachine {
    private static final String TOOLTIP_PREFIX = "sog_enhanced_core.machine.sec_industrial_bender.tooltip.";

    private static final int BUILT_IN_PARALLEL = 4;

    private int parallelLimit() {
        int total = BUILT_IN_PARALLEL;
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
            ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY
    };

    IndustrialBender(IMachineBlockEntity holder) {
        super(holder);
    }

    @Override
    public void addDisplayText(List<Component> textList) {
        super.addDisplayText(textList);
        SECMachines.appendOverclockAndParallelLines(this, textList, BUILT_IN_PARALLEL, parallelLimit());
    }

    static void register() {
        GTRegistration.REGISTRATE.multiblock("sec_industrial_bender", IndustrialBender::new)
                .langValue("工业卷板机")
                .rotationState(RotationState.NON_Y_AXIS)
                .recipeType(GTRecipeTypes.BENDER_RECIPES)
                .recipeModifiers(
                        (machine, recipe) -> ModifierFunction.builder().durationMultiplier(1 / 3.0).build(),
                        (machine, recipe) -> SECMachines.parallel(machine, recipe,
                                ((IndustrialBender) machine).parallelLimit()),
                        SECMachines.UV_PERFECT_OVERCLOCK_SUBTICK,
                        (machine, recipe) -> ModifierFunction.builder().eutMultiplier(0.8).build())
                .appearanceBlock(() -> SECMachines.block("secure_maceration_casing"))
                .tooltipBuilder((stack, tooltip) -> addTooltips(tooltip))
                .pattern(IndustrialBender::createPattern)
                .workableCasingModel(
                        new ResourceLocation("gtceu", "block/casings/gcym/secure_maceration_casing"),
                        new ResourceLocation("gtceu", "block/machines/bender"))
                .register();
    }

    private static BlockPattern createPattern(MultiblockMachineDefinition definition) {
        FactoryBlockPattern pattern = FactoryBlockPattern.start();
        // Progressive roller arc bender: 11 wide (x) × 5 high (y) × 5 deep (z).
        // aisle a corresponds to z = a (a=0 back, a=4 front); 5 rows for y = 0..4 (bottom to top).
        // All 55 y=0 base cells are S (hatch-capable); every y > 0 position forbids hatches.
        pattern.aisle( // a=0, z=0 (back)
                "SSSSSSSSSSS",
                "GRRRRRRRRRG",
                "M PPPPPPP M",
                "GRRRRRRRRRG",
                "           ");
        pattern.aisle( // a=1, z=1
                "SSSSSSSSSSS",
                "GRRRRRRRRRG",
                "M PPPPPPP M",
                "GRRRRRRRRRG",
                "           ");
        pattern.aisle( // a=2, z=2
                "SSSSSSSSSSS",
                "M         M",
                "GRRRRRRRRRG",
                "M PPPPPPP M",
                "GRRRRRRRRRG");
        pattern.aisle( // a=3, z=3
                "SSSSSSSSSSS",
                "M         M",
                "GRRRRRRRRRG",
                "M PPPPPPP M",
                "GRRRRRRRRRG");
        pattern.aisle( // a=4, z=4 (front)
                "SSSSSSSSSSS",
                "Y   MCM   Y",
                "GRRRRRRRRRG",
                "M PPPPPPP M",
                "           ");

        TraceabilityPredicate hatchCasing = Predicates.blocks(SECMachines.block("inert_machine_casing"))
                .or(Predicates.abilities(PartAbility.MAINTENANCE).setExactLimit(1))
                .or(Predicates.abilities(PartAbility.INPUT_ENERGY).setMinGlobalLimited(1).setMaxGlobalLimited(2))
                .or(Predicates.abilities(PartAbility.PARALLEL_HATCH).setMaxGlobalLimited(2))
                .or(SECMachines.ports());

        return pattern
                .where('C', Predicates.controller(Predicates.blocks(definition.getBlock())))
                .where('S', hatchCasing)
                .where('M', Predicates.blocks(SECMachines.block("secure_maceration_casing")))
                .where('G', Predicates.blocks(SECMachines.block("steel_gearbox")))
                .where('R', Predicates.blocks(SECMachines.block("titanium_gearbox")))
                .where('P', Predicates.blocks(SECMachines.block("assembly_line_grating")))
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
