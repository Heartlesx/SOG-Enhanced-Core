package net.minecraft.client.gui.components;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
public class Button {
    public interface OnPress { void onPress(Button button); }
    private final Component message;
    private final OnPress onPress;
    public Button(int x, int y, int width, int height, Component message, OnPress onPress) {
        this.message = message;
        this.onPress = onPress;
    }
    public Component getMessage() { return message; }
    public void click() { if (onPress != null) onPress.onPress(this); }
    public void m_87963_(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {}
}
