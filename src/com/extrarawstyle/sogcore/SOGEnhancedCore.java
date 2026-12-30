package com.extrarawstyle.sogcore;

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
}
