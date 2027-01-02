package com.extrarawstyle.sogcore.item;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * GT MetaMachineBlock.use() still opens the GUI while sneaking, so intercept RightClickBlock before
 * block interaction runs and set useBlock/useItem to DENY. The actual cut/paste runs only here on
 * the server (PatternBufferShearsItem.onItemUseFirst only blocks subsequent ItemStack.useOn).
 */
@Mod.EventBusSubscriber(modid = SECItems.MODID)
public final class PatternBufferShearsEvents {
    private PatternBufferShearsEvents() {}

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack held = event.getItemStack();
        if (!(held.m_41720_() instanceof PatternBufferShearsItem)) {
            return;
        }
        var level = event.getLevel();
        var pos = event.getPos();
        var player = event.getEntity();

        event.setUseBlock(Event.Result.DENY);
        event.setUseItem(Event.Result.DENY);
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);

        if (!level.m_5776_()) {
            PatternBufferShearsItem.handleUseOn(player, level, pos, held);
        }
    }
}
