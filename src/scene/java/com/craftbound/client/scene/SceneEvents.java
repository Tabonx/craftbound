package com.craftbound.client.scene;

import com.craftbound.Craftbound;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;

@EventBusSubscriber(modid = Craftbound.MODID, value = Dist.CLIENT)
public final class SceneEvents
{
    private static boolean started = false;

    @SubscribeEvent
    public static void onFrame(RenderFrameEvent.Post event)
    {
        TooltipProbe.frameDrawn();
        GameThread.frameDrawn();
        if (!started)
        {
            SoundProbe.listen();
            new SceneRunner().start();
        }
        started = true;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event)
    {
        GameThread.ticked();
    }

    @SubscribeEvent
    public static void onTooltip(RenderTooltipEvent.Pre event)
    {
        TooltipProbe.drawn(event.getComponents(), event.getX(), event.getY());
    }

    // A held item bobs, swings and rises on its own clock.
    @SubscribeEvent
    public static void onHand(RenderHandEvent event)
    {
        event.setCanceled(true);
    }

    private SceneEvents() {}
}
