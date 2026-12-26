ServerEvents.recipes(event => {
    event.recipes.gtceu.assembler('sec_mega_chemical_bath')
        .itemInputs(
            '32x gtceu:iv_chemical_bath',
            '32x gtceu:luv_ore_washer',
            '4x gtceu:large_chemical_bath',
            '8x #gtceu:circuits/luv',
            '8x gtceu:iv_256a_laser_target_hatch'
        )
        .inputFluids('gtceu:polybenzimidazole 8000')
        .itemOutputs('gtceu:sec_mega_chemical_bath')
        .duration(2400)
        .EUt(7700)
})
