package com.extrarawstyle.sogcore.multiblock;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.data.RotationState;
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
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

final class MegaChemicalBath {
    private static final String TOOLTIP_PREFIX = "sog_enhanced_core.machine.sec_mega_chemical_bath.tooltip.";

    private static int parallelLimit(long voltage) {
        if (voltage >= GTValues.V[GTValues.UHV]) return 1024;
        if (voltage >= GTValues.V[GTValues.UV]) return 256;
        if (voltage >= GTValues.V[GTValues.ZPM]) return 64;
        if (voltage >= GTValues.V[GTValues.LuV]) return 16;
        if (voltage >= GTValues.V[GTValues.IV]) return 4;
        return 1;
    }

    private static final ChatFormatting[] COLORS = {
            ChatFormatting.YELLOW, ChatFormatting.GOLD, ChatFormatting.GREEN, ChatFormatting.GRAY,
            ChatFormatting.DARK_AQUA, ChatFormatting.GRAY, ChatFormatting.BLUE, ChatFormatting.GRAY,
            ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.YELLOW, ChatFormatting.GRAY
    };

    private MegaChemicalBath() {}

    static void register() {
        GTRegistration.REGISTRATE.multiblock("sec_mega_chemical_bath", WorkableElectricMultiblockMachine::new)
                .langValue("巨型化学洗选中心")
                .rotationState(RotationState.NON_Y_AXIS)
                .recipeTypes(GTRecipeTypes.CHEMICAL_BATH_RECIPES, GTRecipeTypes.ORE_WASHER_RECIPES)
                .recipeModifiers(
                        (machine, recipe) -> ModifierFunction.builder().durationMultiplier(1 / 1.3).build(),
                        (machine, recipe) -> {
                            var energy = ((WorkableElectricMultiblockMachine) machine).getEnergyContainer();
                            if (energy == null) return ModifierFunction.NULL;
                            int limit = parallelLimit(energy.getHighestInputVoltage());
                            return limit == 1 ? ModifierFunction.IDENTITY : SECMachines.parallel(machine, recipe, limit);
                        },
                        GTRecipeModifiers.OC_NON_PERFECT_SUBTICK,
                        (machine, recipe) -> ModifierFunction.builder().eutMultiplier(0.9).build())
                .appearanceBlock(() -> SECMachines.block("watertight_casing"))
                .tooltipBuilder((stack, tooltip) -> addTooltips(tooltip))
                .pattern(MegaChemicalBath::createPattern)
                .workableCasingModel(
                        new ResourceLocation("gtceu", "block/casings/gcym/watertight_casing"),
                        new ResourceLocation("gtceu", "block/multiblock/gcym/large_chemical_bath"))
                .register();
    }

    private static BlockPattern createPattern(MultiblockMachineDefinition definition) {
        FactoryBlockPattern pattern = FactoryBlockPattern.start();
        pattern.aisle("BBBBBBBBBBB", "WWWWWWWWWWW", "WWWWWWWWWWW", "BBBBBBBBBBB");
        pattern.aisle("BFFFFFFFFFB", "W         W", "W         W", "B         B");
        pattern.aisle("BFFFFFFFFFB", "WTTTTTTTTTW", "W         W", "B         B");
        pattern.aisle("BFFFFFFFFFB", "W         W", "W         W", "B         B");
        pattern.aisle("BFFFFFFFFFB", "W         W", "W         W", "B         B");
        pattern.aisle("BFFFFFFFFFB", "W         W", "W         W", "B         B");
        pattern.aisle("BFFFFFFFFFB", "W         W", "W         W", "B         B");
        pattern.aisle("BFFFFFFFFFB", "W         W", "W         W", "B         B");
        pattern.aisle("BBBBBBBBBBB", "WWWWWWWWWWW", "WWWWWCWWWWW", "BBBBBBBBBBB");

        return pattern
                .where('C', Predicates.controller(Predicates.blocks(definition.getBlock())))
                .where('W', Predicates.blocks(SECMachines.block("watertight_casing")).setMinGlobalLimited(35)
                    .or(Predicates.abilities(PartAbility.MAINTENANCE).setExactLimit(1))
                    .or(Predicates.abilities(PartAbility.INPUT_ENERGY, PartAbility.INPUT_LASER).setMinGlobalLimited(1))
                    .or(SECMachines.ports()))
                .where('F', Predicates.blocks(SECMachines.block("watertight_casing")))
                .where('B', Predicates.blocks(SECMachines.block("iv_machine_casing")))
                .where('T', Predicates.blocks(SECMachines.block("titanium_pipe_casing")))
                .where(' ', Predicates.air())
                .build();
    }

    private static void addTooltips(List<Component> tooltip) {
        for (int i = 0; i < COLORS.length; i++) {
            tooltip.add(Component.m_237115_(TOOLTIP_PREFIX + (i + 1)).m_130940_(COLORS[i]));
        }
    }
}
