GTCEuStartupEvents.registry('gtceu:machine', event => {
    const WorkableMachine = Java.loadClass('com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine')
    const ParallelLogic = Java.loadClass('com.gregtechceu.gtceu.api.recipe.modifier.ParallelLogic')
    const ModifierFunction = Java.loadClass('com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction')
    const ContentModifier = Java.loadClass('com.gregtechceu.gtceu.api.recipe.content.ContentModifier')
    const V = Java.loadClass('com.gregtechceu.gtceu.api.GTValues').V

    // 按最高输入容器原始电压定内置并行上限（不受多个同档仓或低压混装仓干扰）
    // EV 及以下 1；IV 4；LuV 16；ZPM 64；UV 256；UHV 及以上 1024
    const parallel = (machine, recipe) => {
        const energyContainer = machine.getEnergyContainer()
        if (energyContainer == null) return ModifierFunction.NULL
        const voltage = energyContainer.getHighestInputVoltage()
        let limit = 1
        if (voltage >= V[9]) limit = 1024
        else if (voltage >= V[8]) limit = 256
        else if (voltage >= V[7]) limit = 64
        else if (voltage >= V[6]) limit = 16
        else if (voltage >= V[5]) limit = 4
        if (limit <= 1) return ModifierFunction.IDENTITY

        const count = ParallelLogic.getParallelAmount(machine, recipe, limit)
        if (count < 1) return ModifierFunction.NULL
        if (count === 1) return ModifierFunction.IDENTITY
        return ModifierFunction.builder()
            .modifyAllContents(ContentModifier.multiplier(count))
            .eutMultiplier(count)
            .parallels(count)
            .build()
    }

    // 先提速 1.3 倍（在超频前缩短基础耗时），再超频；最后 EU/t x0.9 不影响超频档位判定
    const baseSpeed = () => ModifierFunction.builder().durationMultiplier(1 / 1.3).build()
    const efficiency = () => ModifierFunction.builder().eutMultiplier(0.9).build()

    event.create('sec_mega_chemical_bath', 'multiblock')
        .langValue('巨型化学洗选中心')
        .machine(holder => new WorkableMachine(holder))
        .rotationState(RotationState.NON_Y_AXIS)
        .recipeTypes([GTRecipeTypes.CHEMICAL_BATH_RECIPES, GTRecipeTypes.ORE_WASHER_RECIPES])
        .recipeModifiers([
            baseSpeed,
            parallel,
            GTRecipeModifiers.OC_NON_PERFECT_SUBTICK,
            efficiency
        ])
        .appearanceBlock(() => Block.getBlock('gtceu:watertight_casing'))
        .tooltipBuilder((stack, tooltip) => {
            tooltip.add(Text.yellow('机器类型：化学浸洗机 | 洗矿厂'))
            tooltip.add(Text.gold('描述：用化学溶液清洗和提纯物品与矿石。'))
            tooltip.add(Text.green('   激光靶接入：✓'))
            tooltip.add(Text.gray('      这个多方块可以用激光靶仓供电。'))
            tooltip.add(Text.darkAqua('   子刻：✓'))
            tooltip.add(Text.gray('      这个多方块支持子刻，可突破 1 刻限制！'))
            tooltip.add(Text.blue('   内置并行：✓'))
            tooltip.add(Text.gray('      IV 4 / LuV 16 / ZPM 64 / UV 256 / UHV 及以上 1024，无需并行控制仓。'))
            tooltip.add(Text.gray('      支持普通能源仓与激光靶仓混装，激光供电非必需。'))
            tooltip.add(Text.gray('      基础提速 1.3 倍、EU/t 乘 0.9（并行与超频额外叠乘）。'))
            tooltip.add(Text.yellow('━━━━━━━━━━━━━━━━━━━━'))
            tooltip.add(Text.gray('JEI 可查看多方块结构与仓室位置。'))
        })
        .pattern(definition => FactoryBlockPattern.start()
            .aisle('BBBBBBBBBBB', 'WWWWWWWWWWW', 'WWWWWWWWWWW', 'BBBBBBBBBBB')
            .aisle('BFFFFFFFFFB', 'W         W', 'W         W', 'B         B')
            .aisle('BFFFFFFFFFB', 'WTTTTTTTTTW', 'W         W', 'B         B')
            .aisle('BFFFFFFFFFB', 'W         W', 'W         W', 'B         B')
            .aisle('BFFFFFFFFFB', 'W         W', 'W         W', 'B         B')
            .aisle('BFFFFFFFFFB', 'W         W', 'W         W', 'B         B')
            .aisle('BFFFFFFFFFB', 'W         W', 'W         W', 'B         B')
            .aisle('BFFFFFFFFFB', 'W         W', 'W         W', 'B         B')
            .aisle('BBBBBBBBBBB', 'WWWWWWWWWWW', 'WWWWWCWWWWW', 'BBBBBBBBBBB')
            .where('C', Predicates.controller(Predicates.blocks(definition.get())))
            .where('W', Predicates.blocks('gtceu:watertight_casing').setMinGlobalLimited(35)
                .or(Predicates.abilities(PartAbility.MAINTENANCE).setExactLimit(1))
                .or(Predicates.abilities(PartAbility.INPUT_ENERGY, PartAbility.INPUT_LASER).setMinGlobalLimited(1))
                .or(Predicates.abilities(PartAbility.IMPORT_ITEMS, PartAbility.EXPORT_ITEMS,
                    PartAbility.IMPORT_FLUIDS, PartAbility.EXPORT_FLUIDS))
                .or(Predicates.blocks('gtceu:me_pattern_buffer', 'gtmutils:expanded_me_pattern_buffer')))
            .where('F', Predicates.blocks('gtceu:watertight_casing'))
            .where('B', Predicates.blocks('gtceu:iv_machine_casing'))
            .where('T', Predicates.blocks('gtceu:titanium_pipe_casing'))
            .where(' ', Predicates.air())
            .build())
        .workableCasingModel('gtceu:block/casings/gcym/watertight_casing',
            'gtceu:block/multiblock/gcym/large_chemical_bath')
})
