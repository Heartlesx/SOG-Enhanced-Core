ServerEvents.recipes(event => {
    event.recipes.gtceu.assembler('sec_mass_smelting_cluster')
        .itemInputs(
            '64x gtceu:iv_alloy_smelter',
            '16x gtceu:alloy_blast_smelter',
            '4x #gtceu:circuits/iv',
            '12x gtceu:rtm_alloy_quadruple_wire'
        )
        .inputFluids('gtceu:polybenzimidazole 16000')
        .itemOutputs('gtceu:sec_mass_smelting_cluster')
        .duration(2400)
        .EUt(7700)
})
