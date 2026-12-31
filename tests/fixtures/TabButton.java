package appeng.client.gui.widgets;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import java.util.ArrayList;
import java.util.List;
public class TabButton extends Button {
    private final ItemStack icon;
    private boolean selected;
    public TabButton(ItemStack icon, Component message, OnPress onPress) {
        super(0, 0, 20, 20, message, onPress);
        this.icon = icon;
    }
    public void setSelected(boolean selected) { this.selected = selected; }
    public boolean isSelected() { return selected; }
    public ItemStack getIcon() { return icon; }
    public List<Component> getTooltipMessage() { return new ArrayList<>(); }
    public void m_87963_(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {}
}
