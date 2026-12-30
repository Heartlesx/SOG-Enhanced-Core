package com.extrarawstyle.sogcore;

import com.extrarawstyle.sogcore.diagnostics.Diagnostics;

import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod("sog_enhanced_core")
@Mod.EventBusSubscriber(modid = "sog_enhanced_core")
public final class SOGEnhancedCore {
    private static volatile boolean stopping;

    public static boolean isStopping() {
        return stopping;
    }

    @SubscribeEvent
    public static void stopping(ServerStoppingEvent event) {
        stopping = true;
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        stopping = false;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            Diagnostics.startTick();
        } else {
            Diagnostics.endTick();
        }
    }
}
