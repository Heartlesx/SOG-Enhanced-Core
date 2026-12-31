package com.extrarawstyle.sogcore.circuit;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.ref.WeakReference;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Client-side player preference for replacing recipe-allowed circuits with universal circuits
 * during EMI pattern filling. Defaults to enabled. Values are saved locally per save/server and
 * per player UUID so players and servers stay isolated. No tick handler, no reflection and no
 * event subscription: state is read lazily when queried and the properties file is read at most
 * once per game session and written only when the player toggles the button.
 *
 * <p>Only weak references to the current player/server objects are kept, so leaving a world never
 * pins the level in memory. The saved key stores the full normalized save path or server address
 * (properties files are ISO-8859-1 with Unicode escapes, so CJK paths round-trip unchanged).</p>
 */
public final class CircuitPreference {
    private static final String FILE_NAME = "circuit_preferences.properties";
    private static final Properties STORE = new Properties();
    private static boolean loaded;
    private static String currentKey = "";
    private static boolean currentValue = true;
    private static WeakReference<LocalPlayer> lastPlayer = new WeakReference<>(null);
    private static WeakReference<IntegratedServer> lastServer = new WeakReference<>(null);
    private static WeakReference<ServerData> lastServerData = new WeakReference<>(null);

    private CircuitPreference() {
    }

    /** Returns whether universal-circuit replacement is enabled for the current player. Default true. */
    public static boolean enabled() {
        refreshContext();
        return currentValue;
    }

    /** Toggles the preference for the current player and saves it immediately. */
    public static void toggle() {
        set(!enabled());
    }

    /** Sets the preference for the current player and saves it immediately. */
    public static void set(boolean on) {
        refreshContext();
        currentValue = on;
        if (currentKey.isEmpty()) {
            return;
        }
        synchronized (STORE) {
            ensureLoaded();
            STORE.setProperty(currentKey, Boolean.toString(on));
            save();
        }
    }

    private static void refreshContext() {
        Minecraft mc = Minecraft.m_91087_();
        if (mc == null) {
            clearContext();
            return;
        }
        LocalPlayer player = mc.f_91074_;
        if (player == null) {
            clearContext();
            return;
        }
        IntegratedServer server = mc.m_91092_();
        ServerData serverData = server == null ? mc.m_91089_() : null;
        if (player == lastPlayer.get() && server == lastServer.get() && serverData == lastServerData.get()) {
            return;
        }
        lastPlayer = new WeakReference<>(player);
        lastServer = new WeakReference<>(server);
        lastServerData = new WeakReference<>(serverData);
        String scope;
        if (server != null) {
            Path root = server.m_129843_(LevelResource.f_78182_);
            scope = "save:" + (root == null ? "" : root.toAbsolutePath().normalize().toString());
        } else if (serverData != null) {
            String address = serverData.f_105363_;
            if (address == null || address.isEmpty()) {
                address = serverData.f_105362_;
            }
            scope = "server:" + (address == null ? "" : address);
        } else {
            scope = "server:unknown";
        }
        currentKey = scope + "|" + player.m_20148_();
        currentValue = readValue(currentKey, true);
    }

    private static void clearContext() {
        lastPlayer = new WeakReference<>(null);
        lastServer = new WeakReference<>(null);
        lastServerData = new WeakReference<>(null);
        currentKey = "";
    }

    private static Path configFile() {
        Minecraft mc = Minecraft.m_91087_();
        if (mc == null || mc.f_91069_ == null) {
            return null;
        }
        return mc.f_91069_.toPath().resolve("config").resolve("sog_enhanced_core").resolve(FILE_NAME);
    }

    private static boolean readValue(String key, boolean fallback) {
        if (key.isEmpty()) {
            return fallback;
        }
        synchronized (STORE) {
            ensureLoaded();
            String v = STORE.getProperty(key);
            return v == null ? fallback : Boolean.parseBoolean(v);
        }
    }

    private static void ensureLoaded() {
        if (loaded) {
            return;
        }
        Path file = configFile();
        if (file == null) {
            return;
        }
        loaded = true;
        if (Files.isRegularFile(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                STORE.load(in);
            } catch (IOException ignored) {
            }
        }
    }

    private static void save() {
        Path file = configFile();
        if (file == null || currentKey.isEmpty()) {
            return;
        }
        try {
            Files.createDirectories(file.getParent());
            try (OutputStream out = Files.newOutputStream(file)) {
                STORE.store(out, "SEC AE pattern terminal universal circuit preference");
            }
        } catch (IOException ignored) {
        }
    }
}
