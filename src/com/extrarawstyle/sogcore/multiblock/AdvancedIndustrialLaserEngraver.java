package com.extrarawstyle.sogcore.multiblock;

import com.gregtechceu.gtceu.api.capability.IEnergyContainer;
import com.gregtechceu.gtceu.api.capability.IParallelHatch;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.EURecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeHandler;
import com.gregtechceu.gtceu.api.data.RotationState;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.multiblock.CleanroomType;
import com.gregtechceu.gtceu.api.machine.multiblock.DummyCleanroom;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.misc.EnergyContainerList;
import com.gregtechceu.gtceu.api.pattern.BlockPattern;
import com.gregtechceu.gtceu.api.pattern.FactoryBlockPattern;
import com.gregtechceu.gtceu.api.pattern.Predicates;
import com.gregtechceu.gtceu.api.pattern.TraceabilityPredicate;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableLaserContainer;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.common.data.GTRecipeModifiers;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.common.registry.GTRegistration;
import java.util.ArrayList;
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
            ChatFormatting.GRAY, ChatFormatting.GRAY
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

    // The fixed K lens is an IV 4096A laser target hatch whose NotifiableLaserContainer registers
    // as IO.IN + EURecipeCapability and IEnergyContainer (8192V / 4096A). Vanilla getEnergyContainer()
    // merges it into EnergyContainerList, inflating inputVoltage and getOverclockVoltage() to UIV
    // while the laser buffer itself supplies 0 EU. Exclude laser hatch buffers here.
    @Override
    public EnergyContainerList getEnergyContainer() {
        List<IRecipeHandler<?>> handlers = getCapabilitiesFlat(IO.IN, EURecipeCapability.CAP);
        if (handlers.isEmpty()) {
            handlers = getCapabilitiesFlat(IO.OUT, EURecipeCapability.CAP);
        }
        List<IEnergyContainer> containers = new ArrayList<>();
        for (var handler : handlers) {
            if (handler instanceof IEnergyContainer container && !(handler instanceof NotifiableLaserContainer)) {
                containers.add(container);
            }
        }
        return this.energyContainer = new EnergyContainerList(containers);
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

    static void register() {
        GTRegistration.REGISTRATE.multiblock("sec_advanced_industrial_laser_engraver", AdvancedIndustrialLaserEngraver::new)
                .langValue("进阶工业激光蚀刻机")
                .rotationState(RotationState.ALL)
                .recipeType(GTRecipeTypes.LASER_ENGRAVER_RECIPES)
                .recipeModifiers(
                        (machine, recipe) -> ModifierFunction.builder().durationMultiplier(1 / 1.5).build(),
                        (machine, recipe) -> SECMachines.parallel(machine, recipe,
                                ((AdvancedIndustrialLaserEngraver) machine).parallelLimit()),
                        GTRecipeModifiers.OC_NON_PERFECT_SUBTICK,
                        GTRecipeModifiers.BATCH_MODE,
                        (machine, recipe) -> ModifierFunction.builder().eutMultiplier(0.8).build())
                .appearanceBlock(() -> SECMachines.block("iv_machine_casing"))
                .tooltipBuilder((stack, tooltip) -> addTooltips(tooltip))
                .pattern(AdvancedIndustrialLaserEngraver::createPattern)
                .workableCasingModel(
                        new ResourceLocation("gtceu", "block/casings/voltage/iv/side"),
                        new ResourceLocation("gtceu", "block/machines/sec_laser_engraver"))
                .register();
    }

    private static BlockPattern createPattern(MultiblockMachineDefinition definition) {
        FactoryBlockPattern pattern = FactoryBlockPattern.start();
        // 7 wide (x) × 9 high (y) × 7 deep (z). aisles are ordered back to front:
        // aisle a corresponds to model z = 6 - a; each aisle has 9 strings for y = 0..8 (bottom to top);
        // each row's c-th character corresponds to model x = c.
        pattern.aisle( // a=0, z=6
                "ZZZZZZZ",
                "HYZVZYH",
                "LLLLLLL",
                "LLLLLLL",
                "LVFFFVL",
                "LLPLPLL",
                "LLLLLLL",
                "LLLLLLL",
                "Y     Y");
        pattern.aisle( // a=1, z=5
                "ZZZZZZZ",
                "FZZZZZF",
                "LXXXXXL",
                "LLLLLLL",
                "L PBP L",
                "LTLLLTL",
                "L     L",
                "LZZZZZL",
                "       ");
        pattern.aisle( // a=2, z=4
                "ZZZZZZZ",
                "ZZZZZZZ",
                "LXXXXXL",
                "L     L",
                "V     V",
                "L     L",
                "L     L",
                "LZZZZZL",
                "       ");
        pattern.aisle( // a=3, z=3
                "ZZZZZZZ",
                "VZZZZZV",
                "LXXXXXL",
                "L     L",
                "LB   BL",
                "F     F",
                "L     L",
                "LZVVVZL",
                "  XXX  ");
        pattern.aisle( // a=4, z=2
                "ZZZZZZZ",
                "ZZZZZZZ",
                "LXXXXXL",
                "L AXX L",
                "V     V",
                "L     L",
                "L     L",
                "LYVVVYL",
                "  ZZZ  ");
        pattern.aisle( // a=5, z=1
                "ZZZZZZZ",
                "FZZZZZF",
                "LXXXXXL",
                "L AAA L",
                "L  M  L",
                "L PKT L",
                "LZZZZZL",
                "LZZZZZL",
                "       ");
        pattern.aisle( // a=6, z=0
                "ZZZZZZZ",
                "HYZCZYH",
                "LLLLLLL",
                "LGGGGGL",
                "LGGGGGL",
                "LGGGGGL",
                "LLLLLLL",
                "LLLLLLL",
                "R     B");

        TraceabilityPredicate casing = Predicates.blocks(SECMachines.block("laser_safe_engraving_casing"))
                .or(Predicates.abilities(PartAbility.MAINTENANCE).setExactLimit(1))
                .or(Predicates.abilities(PartAbility.INPUT_ENERGY).setMinGlobalLimited(1).setMaxGlobalLimited(2))
                .or(Predicates.abilities(PartAbility.PARALLEL_HATCH).setMaxGlobalLimited(1))
                .or(SECMachines.ports());

        return pattern
                .where('C', Predicates.controller(Predicates.blocks(definition.getBlock())))
                .where('L', casing)
                .where('Z', Predicates.blocks(SECMachines.block("iv_machine_casing")))
                .where('X', Predicates.blocks(SECMachines.block("assembly_line_grating")))
                .where('V', Predicates.blocks(SECMachines.block("computer_heat_vent")))
                .where('G', Predicates.blocks(SECMachines.block("cleanroom_glass")))
                .where('F', Predicates.blocks(SECMachines.block("filter_casing")))
                .where('Y', Predicates.blocks(SECMachines.block("yellow_stripes_block_a")))
                .where('P', Predicates.blocks(SECMachines.block("high_power_casing")))
                .where('H', Predicates.blocks(SECMachines.block("laser_hazard_sign_block")))
                .where('A', Predicates.blocks(SECMachines.block("assembly_line_casing")))
                .where('B', Predicates.blocks(SECMachines.block("cyan_borderless_lamp")))
                .where('T', Predicates.blocks(SECMachines.block("hssg_coil_block")))
                .where('M', Predicates.blocks(SECMachines.block("magenta_borderless_lamp")))
                .where('R', Predicates.blocks(SECMachines.block("red_borderless_lamp")))
                .where('K', Predicates.blocks(SECMachines.block("iv_4096a_laser_target_hatch")))
                .where(' ', Predicates.any())
                .build();
    }

    private static void addTooltips(List<Component> tooltip) {
        for (int i = 0; i < COLORS.length; i++) {
            tooltip.add(Component.m_237115_(TOOLTIP_PREFIX + (i + 1)).m_130940_(COLORS[i]));
        }
    }
}
