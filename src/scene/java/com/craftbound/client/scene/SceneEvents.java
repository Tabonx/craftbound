package com.craftbound.client.scene;

import com.craftbound.Craftbound;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

@EventBusSubscriber(modid = Craftbound.MODID, value = Dist.CLIENT)
public final class SceneEvents
{
    private static boolean started = false;

    @SubscribeEvent
    public static void onFrame(RenderFrameEvent.Post event)
    {
        GameThread.frameDrawn();
        if (!started)
            new SceneRunner().start();
        started = true;
    }

    private SceneEvents() {}
}
