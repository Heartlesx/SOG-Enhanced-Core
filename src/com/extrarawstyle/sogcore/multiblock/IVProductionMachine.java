package com.extrarawstyle.sogcore.multiblock;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.capability.IEnergyContainer;
import com.gregtechceu.gtceu.api.capability.IParallelHatch;
import com.gregtechceu.gtceu.api.capability.recipe.EURecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeHandler;
import com.gregtechceu.gtceu.api.data.RotationState;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.CleanroomType;
import com.gregtechceu.gtceu.api.machine.multiblock.DummyCleanroom;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableLaserContainer;
import com.gregtechceu.gtceu.api.misc.EnergyContainerList;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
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

/**
 * IV trio controllers: precision assembler (0), high-speed mixing array (1),
 * multi-stage circuit assembler (2). Structure patterns live in {@link IVPatterns}.
 */
final class IVProductionMachine extends WorkableElectricMultiblockMachine {
    private static final String GUI_PREFIX = "sog_enhanced_core.gui.iv_production.";

    private static final ChatFormatting[] TOOLTIP_COLORS = {
            ChatFormatting.YELLOW, ChatFormatting.GOLD, ChatFormatting.GREEN, ChatFormatting.GRAY,
            ChatFormatting.DARK_AQUA, ChatFormatting.GRAY, ChatFormatting.GOLD, ChatFormatting.GRAY,
            ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY,
            ChatFormatting.YELLOW, ChatFormatting.GRAY, ChatFormatting.GRAY, ChatFormatting.GRAY,
            ChatFormatting.GRAY, ChatFormatting.GRAY
    };

    private final int builtInParallel;
    private final double speedMultiplier;
    private final double eutMultiplier;

    IVProductionMachine(IMachineBlockEntity holder, int builtInParallel,
                        double speedMultiplier, double eutMultiplier) {
        super(holder);
        this.builtInParallel = builtInParallel;
        this.speedMultiplier = speedMultiplier;
        this.eutMultiplier = eutMultiplier;
    }

    private int parallelLimit() {
        int total = builtInParallel;
        for (var part : getParts()) {
            if (part instanceof IParallelHatch hatch) total += hatch.getCurrentParallel();
        }
        return total;
    }

    // Exclude laser target buffers defensively (lasers are forbidden by the pattern).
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

    // Shared source for native GUI (idle), Jade and TOP.
    @Override
    public Optional<IParallelHatch> getParallelHatch() {
        return isFormed() ? Optional.of(this::parallelLimit) : Optional.empty();
    }

    @Override
    public void onStructureFormed() {
        super.onStructureFormed();
        setCleanroom(DummyCleanroom.createForTypes(List.of(CleanroomType.CLEANROOM, CleanroomType.STERILE_CLEANROOM)));
    }

    // GT computes the formed tier from the highest input voltage, promoting two matching hatches.
    private boolean isLosslessSubtickUnlocked() {
        return getOverclockTier() >= GTValues.UV;
    }

    @Override
    public void addDisplayText(List<Component> textList) {
        super.addDisplayText(textList);
        if (!isFormed()) return;
        boolean lossless = isLosslessSubtickUnlocked();
        textList.add(Component.m_237115_(GUI_PREFIX + (lossless ? "oc.lossless" : "oc.normal"))
                .m_130940_(lossless ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
        textList.add(Component.m_237110_(GUI_PREFIX + "parallel", builtInParallel, parallelLimit())
                .m_130940_(ChatFormatting.AQUA));
        if (!lossless) {
            textList.add(Component.m_237115_(GUI_PREFIX + "oc.hint").m_130940_(ChatFormatting.GRAY));
        }
    }

    private static ModifierFunction overclock(MetaMachine machine, GTRecipe recipe) {
        IVProductionMachine self = (IVProductionMachine) machine;
        return (self.isLosslessSubtickUnlocked()
                ? GTRecipeModifiers.OC_PERFECT_SUBTICK
                : GTRecipeModifiers.OC_NON_PERFECT_SUBTICK).getModifier(machine, recipe);
    }

    static void registerAll() {
        // 0: 精密组装机 (ASSEMBLER), speed x1.7, EU/t x0.80, built-in 16 parallel.
        registerMachine(0, "sec_precision_assembler", "精密组装机",
                GTRecipeTypes.ASSEMBLER_RECIPES, 16, 1.7, 0.80,
                "large_scale_assembler_casing",
                "block/casings/gcym/large_scale_assembling_casing",
                "block/multiblock/gcym/large_assembler");
        // 1: 高速搅拌阵列 (MIXER), speed x2, EU/t x0.80, built-in 32 parallel.
        registerMachine(1, "sec_high_speed_mixing_array", "高速搅拌阵列",
                GTRecipeTypes.MIXER_RECIPES, 32, 2.0, 0.80,
                "reaction_safe_mixing_casing",
                "block/casings/gcym/reaction_safe_mixing_casing",
                "block/multiblock/gcym/large_mixer");
        // 2: 多级电路组装机 (CIRCUIT_ASSEMBLER), speed x3, EU/t x0.75, built-in 12 parallel.
        registerMachine(2, "sec_multi_stage_circuit_assembler", "多级电路组装机",
                GTRecipeTypes.CIRCUIT_ASSEMBLER_RECIPES, 12, 3.0, 0.75,
                "computer_casing",
                "block/casings/hpca/computer_casing/side",
                "block/multiblock/gcym/large_circuit_assembler");
    }

    private static void registerMachine(int index, String id, String lang, com.gregtechceu.gtceu.api.recipe.GTRecipeType recipeType,
                                        int builtInParallel, double speed, double eut,
                                        String appearanceBlock, String casingTexture, String overlayTexture) {
        String prefix = "sog_enhanced_core.machine." + id + ".tooltip.";
        GTRegistration.REGISTRATE.multiblock(id, holder -> new IVProductionMachine(holder, builtInParallel, speed, eut))
                .langValue(lang)
                .rotationState(RotationState.ALL)
                .allowFlip(true)
                .recipeType(recipeType)
                .recipeModifiers(
                        (machine, recipe) -> ModifierFunction.builder()
                                .durationMultiplier(1.0 / ((IVProductionMachine) machine).speedMultiplier).build(),
                        (machine, recipe) -> SECMachines.parallel(machine, recipe,
                                ((IVProductionMachine) machine).parallelLimit()),
                        IVProductionMachine::overclock,
                        GTRecipeModifiers.BATCH_MODE,
                        (machine, recipe) -> ModifierFunction.builder()
                                .eutMultiplier(((IVProductionMachine) machine).eutMultiplier).build())
                .appearanceBlock(() -> SECMachines.block(appearanceBlock))
                .tooltipBuilder((stack, tooltip) -> {
                    for (int i = 0; i < TOOLTIP_COLORS.length; i++) {
                        tooltip.add(Component.m_237115_(prefix + (i + 1)).m_130940_(TOOLTIP_COLORS[i]));
                    }
                })
                .pattern(def -> IVPatterns.create(def, index))
                .workableCasingModel(new ResourceLocation("gtceu", casingTexture),
                        new ResourceLocation("gtceu", overlayTexture))
                .register();
    }
}
