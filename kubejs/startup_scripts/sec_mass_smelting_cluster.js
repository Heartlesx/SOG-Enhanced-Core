GTCEuStartupEvents.registry('gtceu:machine', event => {
    const CoilMachine = Java.loadClass('com.gregtechceu.gtceu.api.machine.multiblock.CoilWorkableElectricMultiblockMachine')
    const ParallelLogic = Java.loadClass('com.gregtechceu.gtceu.api.recipe.modifier.ParallelLogic')
    const ContentModifier = Java.loadClass('com.gregtechceu.gtceu.api.recipe.content.ContentModifier')

    // EV, IV, LuV, ZPM, UV, UHV, UEV, UIV+
    const limits = [1, 2, 4, 16, 64, 256, 1024, 2048]
    const parallel = (machine, recipe) => {
        const index = machine.getTier() - GTValues.EV
        if (index < 0) return ModifierFunction.NULL
        const limit = limits[Math.min(index, limits.length - 1)]
        const count = ParallelLogic.getParallelAmount(machine, recipe, limit)
        if (count < 1) return ModifierFunction.NULL
        if (count === 1) return ModifierFunction.IDENTITY

        // Match GTCEu's parallel hatch, including its separate EU/t multiplier.
        return ModifierFunction.builder()
            .modifyAllContents(ContentModifier.multiplier(count))
            .eutMultiplier(count)
            .parallels(count)
            .build()
    }

    const efficiency = ModifierFunction.builder()
        .eutMultiplier(0.8)
        .durationMultiplier(2 / 3)
        .build()

    event.create('sec_mass_smelting_cluster', 'multiblock')
        .langValue('大规模冶炼集群')
        .machine(holder => new CoilMachine(holder))
        .rotationState(RotationState.NON_Y_AXIS)
        .recipeType('alloy_blast_smelter')
        .recipeModifiers([
            parallel,
            (machine, recipe) => GTRecipeModifiers.ebfOverclock(machine, recipe),
            () => efficiency
        ])
        .appearanceBlock(() => Block.getBlock('gtceu:high_temperature_smelting_casing'))
        // D3 titanium: back to front, bottom to top within each aisle.
        .pattern(definition => FactoryBlockPattern.start()
            .aisle('###WWW###', '###SSS###', '###TTT###', '###WRW###', '###WRW###', '###WWW###', '###WVW###', '###TTT###', '#########', '#########', '#########', '#########', '#########')
            .aisle('###WWW###', '###SSS###', '###TTT###', '###RRR###', '###RRR###', '###WWW###', '###VVV###', '###TPT###', '####P####', '####P####', '#########', '#########', '#########')
            .aisle('###WWW###', '###SSS###', '#########', '#########', '#########', '#########', '#########', '#########', '#########', '####P####', '####W####', '#########', '#########')
            .aisle('WWWWWWWWW', 'SSSSSSSSS', 'TT#WWW#TT', 'WR#RRR#RW', 'WR#RRR#RW', 'WW#RRR#WW', 'WV#WWW#VW', 'TT#TRT#TT', '###TRT###', '###TRT###', '###WWW###', '###RRR###', '###WWW###')
            .aisle('WWWWWWWWW', 'SSSSSSSSS', 'TT#W#W#TT', 'RR#R#R#RR', 'RR#R#R#RR', 'WW#R#R#WW', 'VV#W#W#VV', 'TP#R#R#PT', '#P#R#R#P#', '#PPR#RPP#', '##WW#WW##', '###R#R###', '###WMW###')
            .aisle('WWWWWWWWW', 'SSSSSSSSS', 'TT#WWW#TT', 'WR#RRR#RW', 'WR#RRR#RW', 'WW#RRR#WW', 'WV#WWW#VW', 'TT#TRT#TT', '###TRT###', '###TRT###', '###WWW###', '###RRR###', '###WWW###')
            .aisle('###WWW###', '###SSS###', '#########', '#########', '#########', '#########', '#########', '#########', '#########', '####P####', '####W####', '#########', '#########')
            .aisle('###WWW###', '###SSS###', '###TTT###', '###RRR###', '###RRR###', '###WWW###', '###VVV###', '###TPT###', '####P####', '####P####', '#########', '#########', '#########')
            .aisle('###WWW###', '###SCS###', '###TTT###', '###WRW###', '###WRW###', '###WWW###', '###WVW###', '###TTT###', '#########', '#########', '#########', '#########', '#########')
            .where('C', Predicates.controller(Predicates.blocks(definition.get())))
            .where('M', Predicates.abilities(PartAbility.MUFFLER))
            .where('W', Predicates.blocks('gtceu:robust_machine_casing')
                .or(Predicates.abilities(PartAbility.INPUT_ENERGY).setMinGlobalLimited(1))
                .or(Predicates.abilities(PartAbility.MAINTENANCE))
                .or(Predicates.abilities(PartAbility.IMPORT_ITEMS, PartAbility.EXPORT_ITEMS,
                    PartAbility.IMPORT_FLUIDS, PartAbility.EXPORT_FLUIDS))
                .or(Predicates.blocks('gtceu:me_pattern_buffer', 'gtmutils:expanded_me_pattern_buffer')))
            .where('R', Predicates.heatingCoils())
            .where('T', Predicates.blocks('gtceu:stable_machine_casing'))
            .where('P', Predicates.blocks('gtceu:tungstensteel_pipe_casing'))
            .where('S', Predicates.blocks('gtceu:high_temperature_smelting_casing'))
            .where('V', Predicates.blocks('gtceu:computer_heat_vent'))
            .where('#', Predicates.any())
            .build())
        .workableCasingModel('gtceu:block/casings/gcym/high_temperature_smelting_casing',
            'gtceu:block/multiblock/gcym/blast_alloy_smelter')
})
