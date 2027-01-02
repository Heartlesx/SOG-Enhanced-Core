package com.extrarawstyle.sogcore.multiblock;

import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.pattern.BlockPattern;
import com.gregtechceu.gtceu.api.pattern.FactoryBlockPattern;
import com.gregtechceu.gtceu.api.pattern.Predicates;
import com.gregtechceu.gtceu.api.pattern.TraceabilityPredicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Fixed BBA block patterns for the IV trio (precision assembler, high-speed mixing array,
 * multi-stage circuit assembler).
 *
 * Convention matches AdvancedIndustrialLaserEngraver: aisles run back to front (model z = D-1 down to 0),
 * each aisle's strings run bottom to top (model y = 0 to H-1), and characters run x = 0 to W-1.
 *
 * Symbol legend: C = controller, N = fixed normal casing of that machine,
 * D = precision_mixing_drive, R = high_pressure_fluid_regulator (mixer only).
 * Precision assembler: B = hatch-able base, G = glass, T = grating conveyor, U = station, F = filter.
 * Mixer: B = hatch-able front base row, K = fixed base, T = pipe, U = gearbox, G = glass,
 * P = grating walkway.
 * Circuit assembler: W = computer_casing body (hatch-able), A = advanced_computer_casing chip band,
 * F = filter ridge, G = cleanroom_glass porthole, T = grating conveyor ports, L = console unit.
 */
public final class IVPatterns {
    private IVPatterns() {}

    public static BlockPattern create(MultiblockMachineDefinition definition, int index) {
        return switch (index) {
            case 0 -> precision(definition);
            case 1 -> mixer(definition);
            case 2 -> circuit(definition);
            default -> throw new IllegalArgumentException("Unknown IV trio pattern index: " + index);
        };
    }

    private static Block sogBlock(String path) {
        return ForgeRegistries.BLOCKS.getValue(new ResourceLocation("sog_enhanced_core", path));
    }

    // 9 wide x 4 high x 5 deep; 155 blocks. Hatches may only replace the base B =
    // solid_machine_casing (y=0, 45 cells). Body N = large_scale_assembler_casing, glass,
    // conveyor, station and filter cells are fixed. Interior air is strict; the front recess
    // (#) accepts anything.
    private static BlockPattern precision(MultiblockMachineDefinition definition) {
        FactoryBlockPattern pattern = FactoryBlockPattern.start();
        pattern.aisle("BBBBBBBBB",
                "NNNNNNNNN",
                "NNNNNNNNN",
                "NNNNNNNNN");
        pattern.aisle("BBBBBBBBB",
                "N       N",
                "NFFFFFFFN",
                "NNNNNNNNN");
        pattern.aisle("BBBBBBBBB",
                "GTTTTTTTG",
                "G U U U G",
                "NNFFFFFNN");
        pattern.aisle("BBBBBBBBB",
                "NGGGGGGGN",
                "NGGGGGGGN",
                "NNNNNNNNN");
        pattern.aisle("BBBBBBBBB",
                "N#######C",
                "N#######N",
                "NNNNNNNNN");

        // Hatch abilities: only the base cells accept them.
        TraceabilityPredicate hatches = Predicates.abilities(PartAbility.MAINTENANCE).setExactLimit(1)
                .or(Predicates.abilities(PartAbility.INPUT_ENERGY).setMinGlobalLimited(1).setMaxGlobalLimited(2))
                .or(Predicates.abilities(PartAbility.PARALLEL_HATCH).setMaxGlobalLimited(1))
                .or(SECMachines.ports());
        return pattern
                .where('C', Predicates.controller(Predicates.blocks(definition.getBlock())))
                .where('N', Predicates.blocks(SECMachines.block("large_scale_assembler_casing")))
                .where('B', Predicates.blocks(SECMachines.block("solid_machine_casing")).or(hatches))
                .where('G', Predicates.blocks(SECMachines.block("tempered_glass")))
                .where('T', Predicates.blocks(SECMachines.block("assembly_line_grating")))
                .where('U', Predicates.blocks(SECMachines.block("assembly_line_unit")))
                .where('F', Predicates.blocks(SECMachines.block("filter_casing")))
                .where('#', Predicates.any())
                .where(' ', Predicates.air())
                .build();
    }

    // 9 wide x 8 high x 5 deep; 173 blocks. Three parallel mixing tanks on a fixed base.
    // Hatches may only replace the front base row B = inert_machine_casing (y=0, z=0, 9 cells).
    // K = fixed inert_machine_casing base (36 cells), N = reaction_safe_mixing_casing tank shell/head,
    // T = tungstensteel_pipe_casing (shaft / manifold / riser), U = stainless_steel_gearbox (hub / top reducer),
    // Controller C sits embedded in the middle tank front wall at (x=4, y=1, z=1); (4,1,0) is open space.
    // G = tempered_glass sight window, P = assembly_line_grating walkway, D = precision_mixing_drive (tank motor),
    // R = high_pressure_fluid_regulator (manifold ends). Space outside the tanks accepts anything.
    private static BlockPattern mixer(MultiblockMachineDefinition definition) {
        FactoryBlockPattern pattern = FactoryBlockPattern.start();
        pattern.aisle("KKKKKKKKK",
                " RTTTTTR ",
                " T  T  T ",
                " T  T  T ",
                " T  T  T ",
                " T  T  T ",
                " T  T  T ",
                "         ");
        pattern.aisle("KKKKKKKKK",
                " N  N  N ",
                " N  N  N ",
                " N  N  N ",
                " N  N  N ",
                " N  N  N ",
                " N PN PN ",
                "         ");
        pattern.aisle("KKKKKKKKK",
                "NTNTTNTTN",
                "NTNTTNTTN",
                "NUNNUNNUN",
                "NTNNTNNTN",
                "NTNNTNNTN",
                "NUNPUNPUN",
                " D  D  D ");
        pattern.aisle("KKKKKKKKK",
                " N  C  N ",
                " N  N  N ",
                " G  G  G ",
                " G  G  G ",
                " N  N  N ",
                " N PN PN ",
                "         ");
        pattern.aisle("BBBBBBBBB",
                "         ",
                "         ",
                "         ",
                "         ",
                "         ",
                "PPPPPPPPP",
                "         ");

        // Hatch abilities: only the front base row accepts them.
        TraceabilityPredicate hatches = Predicates.abilities(PartAbility.MAINTENANCE).setExactLimit(1)
                .or(Predicates.abilities(PartAbility.INPUT_ENERGY).setMinGlobalLimited(1).setMaxGlobalLimited(2))
                .or(Predicates.abilities(PartAbility.PARALLEL_HATCH).setMaxGlobalLimited(1))
                .or(SECMachines.ports());
        return pattern
                .where('C', Predicates.controller(Predicates.blocks(definition.getBlock())))
                .where('N', Predicates.blocks(SECMachines.block("reaction_safe_mixing_casing")))
                .where('B', Predicates.blocks(SECMachines.block("inert_machine_casing")).or(hatches))
                .where('K', Predicates.blocks(SECMachines.block("inert_machine_casing")))
                .where('T', Predicates.blocks(SECMachines.block("tungstensteel_pipe_casing")))
                .where('U', Predicates.blocks(SECMachines.block("stainless_steel_gearbox")))
                .where('G', Predicates.blocks(SECMachines.block("tempered_glass")))
                .where('P', Predicates.blocks(SECMachines.block("assembly_line_grating")))
                .where('D', Predicates.blocks(sogBlock("precision_mixing_drive")))
                .where('R', Predicates.blocks(sogBlock("high_pressure_fluid_regulator")))
                .where(' ', Predicates.any())
                .build();
    }

    // 7 wide x 5 high x 5 deep; 133 blocks. Arched clean tunnel: boards enter at the left end and leave at
    // the right end; the body narrows twice on top into an arch carrying a filter ridge.
    // Hatches may replace any body cell W = computer_casing (116 cells). A = advanced_computer_casing chip band,
    // F = filter_casing ridge, G = cleanroom_glass porthole, T = assembly_line_grating conveyor ports,
    // L = assembly_line_unit console. Space outside the body accepts anything.
    private static BlockPattern circuit(MultiblockMachineDefinition definition) {
        FactoryBlockPattern pattern = FactoryBlockPattern.start();
        pattern.aisle("WWWWWWW",
                "WWWWWWW",
                "WWWWWWW",
                "       ",
                "       ");
        pattern.aisle("WWWWWWW",
                "TWWWWWT",
                "WWWWWWW",
                "WWWWWWW",
                "       ");
        pattern.aisle("WWWWWWW",
                "TWWWWWT",
                "WWWWWWW",
                "WWWWWWW",
                "WFFFFFW");
        pattern.aisle("WWWWWWW",
                "TWWWWWT",
                "WWWWWWW",
                "WWAAAWW",
                "       ");
        pattern.aisle("WWWWWWW",
                "WCLWGWW",
                "WWWWWWW",
                "       ",
                "       ");

        // Hatch abilities: every body cell accepts them.
        TraceabilityPredicate hatches = Predicates.abilities(PartAbility.MAINTENANCE).setExactLimit(1)
                .or(Predicates.abilities(PartAbility.INPUT_ENERGY).setMinGlobalLimited(1).setMaxGlobalLimited(2))
                .or(Predicates.abilities(PartAbility.PARALLEL_HATCH).setMaxGlobalLimited(1))
                .or(SECMachines.ports());
        return pattern
                .where('C', Predicates.controller(Predicates.blocks(definition.getBlock())))
                .where('W', Predicates.blocks(SECMachines.block("computer_casing")).or(hatches))
                .where('A', Predicates.blocks(SECMachines.block("advanced_computer_casing")))
                .where('F', Predicates.blocks(SECMachines.block("filter_casing")))
                .where('G', Predicates.blocks(SECMachines.block("cleanroom_glass")))
                .where('T', Predicates.blocks(SECMachines.block("assembly_line_grating")))
                .where('L', Predicates.blocks(SECMachines.block("assembly_line_unit")))
                .where(' ', Predicates.any())
                .build();
    }
}
