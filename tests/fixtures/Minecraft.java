package net.minecraft.client;
import java.io.File;
import java.nio.file.Path;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.level.storage.LevelResource;
public class Minecraft {
    public static Minecraft instance;
    public final File f_91069_ = null;
    public LocalPlayer f_91074_;
    public ServerData serverData;
    public IntegratedServer server;
    public static Minecraft m_91087_() { return instance; }
    public ServerData m_91089_() { return serverData; }
    public IntegratedServer m_91092_() { return server; }
    public Path m_91092_$unused() { return null; }
}
