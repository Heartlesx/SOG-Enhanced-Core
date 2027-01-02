package com.extrarawstyle.sogcore.multiblock;

import com.gregtechceu.gtceu.api.capability.IParallelHatch;
import com.gregtechceu.gtceu.api.data.RotationState;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.multiblock.CleanroomType;
import com.gregtechceu.gtceu.api.machine.multiblock.DummyCleanroom;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.pattern.BlockPattern;
import com.gregtechceu.gtceu.api.pattern.FactoryBlockPattern;
import com.gregtechceu.gtceu.api.pattern.Predicates;
import com.gregtechceu.gtceu.api.pattern.TraceabilityPredicate;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.common.data.GTRecipeModifiers;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.common.registry.GTRegistration;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

final class AdvancedIndustrialLaserEngraver extends WorkableElectricMultiblockMachine {
    private static final String TOOLTIP_PREFIX = "sog_enhanced_core.machine.sec_advanced_industrial_laser_engraver.tooltip.";
    private static final int BUILT_IN_PARALLEL = 8;

    private static final ChatFormatting[] COLORS = {
            ChatFormatting.YELLOW, ChatFormatting.GOLD, ChatFormatting.GREEN, ChatFormatting.GRAY,
            ChatFormatting.DARK_AQUA, ChatFormatting.GRAY, ChatFormatting.BLUE, ChatFormatting.GRAY,
            ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY,
            ChatFormatting.YELLOW, ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY,
            ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY
    };

    AdvancedIndustrialLaserEngraver(IMachineBlockEntity holder) {
        super(holder);
    }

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

    @Override
    public void onStructureFormed() {
        super.onStructureFormed();
        // Built-in cleanroom + sterile cleanroom, so players do not need to build one.
        setCleanroom(DummyCleanroom.createForTypes(List.of(CleanroomType.CLEANROOM, CleanroomType.STERILE_CLEANROOM)));
    }

    @Override
    public void addDisplayText(List<Component> textList) {
        super.addDisplayText(textList);
        SECMachines.appendOverclockAndParallelLines(this, textList, BUILT_IN_PARALLEL, parallelLimit());
    }

    static void register() {
        GTRegistration.REGISTRATE.multiblock("sec_advanced_industrial_laser_engraver", AdvancedIndustrialLaserEngraver::new)
                .langValue("进阶工业激光蚀刻机")
                .rotationState(RotationState.ALL)
                .recipeType(GTRecipeTypes.LASER_ENGRAVER_RECIPES)
                .recipeModifiers(
                        (machine, recipe) -> ModifierFunction.builder().durationMultiplier(1 / 2.3).build(),
                        (machine, recipe) -> SECMachines.parallel(machine, recipe,
                                ((AdvancedIndustrialLaserEngraver) machine).parallelLimit()),
                        SECMachines.UV_PERFECT_OVERCLOCK_SUBTICK,
                        GTRecipeModifiers.BATCH_MODE,
                        (machine, recipe) -> ModifierFunction.builder().eutMultiplier(0.8).build())
                .appearanceBlock(() -> SECMachines.block("high_power_casing"))
                .tooltipBuilder((stack, tooltip) -> addTooltips(tooltip))
                .pattern(AdvancedIndustrialLaserEngraver::createPattern)
                .workableCasingModel(
                        new ResourceLocation("gtceu", "block/casings/hpca/high_power_casing"),
                        new ResourceLocation("gtceu", "block/machines/sec_laser_engraver"))
                .register();
    }

    private static BlockPattern createPattern(MultiblockMachineDefinition definition) {
        FactoryBlockPattern pattern = FactoryBlockPattern.start();
        // Gantry design: 7 wide (x) × 7 high (y) × 7 deep (z). aisles run back to front:
        // aisle a corresponds to z = a (a=0 back, a=6 front); each aisle has 7 strings for
        // y = 0..6 (bottom to top); each row's x-th character corresponds to x.
        // S marks the 22 hatch-capable y=1 positions (all other positions forbid hatches).
        pattern.aisle( // a=0, z=0 (back)
                "DDDDDDD",
                "SSVSVSS",
                "       ",
                "       ",
                "       ",
                "       ",
                "       ");
        pattern.aisle( // a=1, z=1
                "DDDDDDD",
                "SAAAAAS",
                " GGGGG ",
                " GGGGG ",
                "       ",
                "       ",
                "       ");
        pattern.aisle( // a=2, z=2
                "DDDDDDD",
                "SAAAAAS",
                "W KKK W",
                "W     W",
                "W     W",
                "W  T  W",
                "WWWWWWW");
        pattern.aisle( // a=3, z=3
                "DDDDDDD",
                "SAAAAAS",
                "W KKK W",
                "W  L  W",
                "W  L  W",
                "W TPT W",
                "WWWWWWW");
        pattern.aisle( // a=4, z=4
                "DDDDDDD",
                "SAAAAAS",
                "W KKK W",
                "H     H",
                "W     W",
                "W     W",
                "   H   ");
        pattern.aisle( // a=5, z=5
                "DDDDDDD",
                "SAAAAAS",
                "       ",
                "       ",
                "       ",
                "       ",
                "       ");
        pattern.aisle( // a=6, z=6 (front)
                "DDDDDDD",
                "SSSSSSS",
                "   C   ",
                "       ",
                "       ",
                "       ",
                "       ");

        TraceabilityPredicate hatchCasing = Predicates.blocks(SECMachines.block("high_power_casing"))
                .or(Predicates.abilities(PartAbility.MAINTENANCE).setExactLimit(1))
                .or(Predicates.abilities(PartAbility.INPUT_ENERGY).setMinGlobalLimited(1).setMaxGlobalLimited(2))
                .or(Predicates.abilities(PartAbility.PARALLEL_HATCH).setMaxGlobalLimited(1))
                .or(SECMachines.ports());

        return pattern
                .where('C', Predicates.controller(Predicates.blocks(definition.getBlock())))
                .where('D', Predicates.blocks(SECMachines.block("plascrete")))
                .where('W', Predicates.blocks(SECMachines.block("high_power_casing")))
                .where('S', hatchCasing)
                .where('V', Predicates.blocks(SECMachines.block("computer_heat_vent")))
                .where('A', Predicates.blocks(SECMachines.block("assembly_line_grating")))
                .where('G', Predicates.blocks(SECMachines.block("cleanroom_glass")))
                .where('K', Predicates.blocks(SECMachines.block("solid_machine_casing")))
                .where('H', Predicates.blocks(SECMachines.block("laser_hazard_sign_block")))
                .where('L', Predicates.blocks(SECMachines.block("magenta_borderless_lamp")))
                .where('P', Predicates.blocks(SECMachines.block("superconducting_coil")))
                .where('T', Predicates.blocks(SECMachines.block("hssg_coil_block")))
                .where(' ', Predicates.any())
                .build();
    }

    private static void addTooltips(List<Component> tooltip) {
        for (int i = 0; i < COLORS.length; i++) {
            tooltip.add(Component.m_237115_(TOOLTIP_PREFIX + (i + 1)).m_130940_(COLORS[i]));
        }
    }
}
