package com.extrarawstyle.sogcore.emi;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * EMI 插件：给本模组的物品登记搜索别名，玩家在 EMI 搜索框直接输入 SEC / SOG / 模组名就能列出全部。
 *
 * <p>只影响普通搜索（不带 {@code @}）。{@code @} 搜索在 EMI 里只认模组显示名和 mod id，而八台控制器
 * 注册在 gtceu 命名空间下，所以 {@code @SEC} 之类不会命中——这是 EMI 的搜索规则，公开接口改不了。
 *
 * <p>这个类只会被 EMI 的注解扫描加载（{@link EmiEntrypoint}），EMI 不在时不会被触碰，因此不需要在
 * mods.toml 里声明 EMI 依赖。
 */
@EmiEntrypoint
public final class SecEmiPlugin implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        for (Item item : ForgeRegistries.ITEMS) {
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
            if (id == null || !SecEmiAliases.isSecItem(id.m_135827_(), id.m_135815_())) {
                continue;
            }
            EmiStack stack = EmiStack.of(new ItemStack(item));
            for (String alias : SecEmiAliases.ALIASES) {
                registry.addAlias(stack, Component.m_237113_(alias));
            }
        }
    }
}
