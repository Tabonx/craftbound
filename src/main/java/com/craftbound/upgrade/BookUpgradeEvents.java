package com.craftbound.upgrade;

import com.craftbound.Craftbound;
import com.craftbound.platform.CraftboundAttachments;
import com.craftbound.platform.CraftboundItems;
import com.craftbound.platform.ServerLevels;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

// The lens is not carried in the inventory once bound, so it has to be dropped by hand.
@EventBusSubscriber(modid = Craftbound.MODID)
public final class BookUpgradeEvents
{
    @SubscribeEvent
    public static void onDrops(final LivingDropsEvent event)
    {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !player.getData(CraftboundAttachments.BOOK_UPGRADED)
                || ServerLevels.of(player).getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY))
            return;

        player.removeData(CraftboundAttachments.BOOK_UPGRADED);
        event.getDrops().add(new ItemEntity(ServerLevels.of(player), player.getX(), player.getY(), player.getZ(),
                new ItemStack(CraftboundItems.BOOKBINDERS_LENS.get())));
    }

    private BookUpgradeEvents() {}
}
