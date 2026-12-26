package com.craftbound.client;

import com.craftbound.placement.PlaceRecipePayload;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

// Whether the server on the other end runs Craftbound. It is optional there, so the client must
// degrade gracefully: place recipes with the vanilla packet and track obtained items itself.
// Singleplayer always counts as supported, since the client is the server.
public final class ServerSupport
{
    public static boolean installed()
    {
        return accepts(PlaceRecipePayload.TYPE);
    }

    // An older Craftbound there does not know every payload.
    public static boolean accepts(CustomPacketPayload.Type<?> payload)
    {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        return connection != null && connection.hasChannel(payload);
    }

    private ServerSupport() {}
}
