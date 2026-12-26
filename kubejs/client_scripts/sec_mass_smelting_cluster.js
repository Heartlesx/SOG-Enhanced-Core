ItemEvents.tooltip(event => {
    event.addAdvanced('gtceu:sec_mass_smelting_cluster', (item, advanced, text) => {
        let index = 1
        const line = value => text.add(index++, Text.of(value))

        line('§e合金冶炼炉 §8· §7四座副炉与中央高温核心协同冶炼')
        line('§7支持全部合金冶炼炉配方及子刻超频')
        line('§7运行速度 §a150%   §7每刻耗电 §a80%')
        line('§7最大并行 §d2048   §7最高电压 §bMAX')

        if (event.isShift()) {
            line('§6电压等级 §8· §6并行上限')
            line('§bEV §f1     §bIV §f2     §bLuV §f4     §bZPM §f16')
            line('§bUV §f64    §bUHV §f256   §bUEV §f1024')
            line('§bUIV～MAX §f2048')
        } else {
            line('§7按住 §eShift §7查看各电压等级的并行上限')
        }

        if (event.isCtrl()) {
            line('§6炉温加成')
            line('§7超过配方温度，每 §e900 K §7使超频前耗电 §a×95%')
            line('§7每超过 §e1800 K §7获得 §a1 次完美超频')
            line('§7MV 以上每升一档电压，炉温 §a+100 K')
        } else {
            line('§7按住 §eCtrl §7查看炉温加成')
        }

        line('§6结构要求 §8· §79×9×13')
        line('§7主炉顶部正中心必须安装 §e1 个消声仓')
        line('§7其他仓室仅可替换钨钢机械方块')
        line('§7支持 ME 样板总成、扩展 ME 样板总成及自动维护仓')
    })
})
