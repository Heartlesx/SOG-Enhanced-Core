package gro;

import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod("gtceu_recipe_optimization")
@Mod.EventBusSubscriber(modid = "gtceu_recipe_optimization")
public final class Optimization {
    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            Diagnostics.startTick();
        } else {
            Diagnostics.endTick();
        }
    }
}
