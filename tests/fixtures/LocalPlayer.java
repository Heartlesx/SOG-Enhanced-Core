package net.minecraft.client.player;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
public class LocalPlayer {
    public final UUID uuid;
    public final List<String> messages = new ArrayList<>();
    public LocalPlayer(UUID uuid) { this.uuid = uuid; }
    public UUID m_20148_() { return uuid; }
    public void m_213846_(Component component) { messages.add(component == null ? null : component.getText()); }
}
