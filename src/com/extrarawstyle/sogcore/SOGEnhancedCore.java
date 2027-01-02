package com.extrarawstyle.sogcore;

import com.extrarawstyle.sogcore.block.SECBlocks;
import com.extrarawstyle.sogcore.item.SECItems;
import com.extrarawstyle.sogcore.multiblock.SECMachines;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;

import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod("sog_enhanced_core")
@Mod.EventBusSubscriber(modid = "sog_enhanced_core")
public final class SOGEnhancedCore {
    private static volatile boolean stopping;

    public static boolean isStopping() {
        return stopping;
    }

    public SOGEnhancedCore(FMLJavaModLoadingContext context) {
        context.getModEventBus()
                .addGenericListener(MachineDefinition.class, SECMachines::register);
        SECBlocks.register(context.getModEventBus());
        SECItems.register(context.getModEventBus());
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
