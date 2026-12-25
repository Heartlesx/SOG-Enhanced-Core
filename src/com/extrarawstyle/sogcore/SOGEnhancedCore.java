package com.extrarawstyle.sogcore;

import com.extrarawstyle.sogcore.diagnostics.Diagnostics;

import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod("sog_enhanced_core")
@Mod.EventBusSubscriber(modid = "sog_enhanced_core")
public final class SOGEnhancedCore {
    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            Diagnostics.startTick();
        } else {
            Diagnostics.endTick();
        }
    }
}
