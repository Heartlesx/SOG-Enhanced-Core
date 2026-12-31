package com.extrarawstyle.sogcore.circuit;

import appeng.client.gui.widgets.TabButton;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Independent icon button for AE2 pattern terminals toggling universal-circuit replacement
 * on or off for the local player.
 */
public class CircuitToggleButton extends TabButton {
    private static final String PREFIX = "通用电路替换";

    public CircuitToggleButton() {
        super(icon(), Component.m_237115_(PREFIX), button -> CircuitPreference.toggle());
        this.setSelected(CircuitPreference.enabled());
    }

    private static ItemStack icon() {
        Item item = BuiltInRegistries.f_257033_.m_7745_(
                new ResourceLocation("kubejs", "iv_universal_circuit"));
        if (item == null || item == Items.f_41852_) {
            return ItemStack.f_41583_;
        }
        return new ItemStack(item);
    }

    @Override
    public void m_87963_(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.setSelected(CircuitPreference.enabled());
        super.m_87963_(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public List<Component> getTooltipMessage() {
        boolean on = CircuitPreference.enabled();
        return List.of(
                Component.m_237115_(PREFIX + (on ? "：已开启" : "：已关闭"))
                        .m_130940_(on ? ChatFormatting.GREEN : ChatFormatting.RED),
                Component.m_237115_("§7EMI 填充样板时，自动替换原配方允许的通用电路"),
                Component.m_237115_("§7只影响下一次 EMI 填充；按存档/服务器与玩家分别保存"),
                Component.m_237115_("§7点击切换"));
    }
}
