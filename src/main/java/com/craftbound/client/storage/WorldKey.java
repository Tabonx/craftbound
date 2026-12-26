package com.craftbound.client.storage;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

public final class WorldKey
{
    // An unusual connection, neither a save nor a listed server, shares one bucket rather than losing
    // its data.
    public static WorldId current()
    {
        Minecraft minecraft = Minecraft.getInstance();
        MinecraftServer server = minecraft.getSingleplayerServer();
        if (server != null)
            return WorldId.save(server.getWorldPath(LevelResource.ROOT), server.getWorldData().getLevelName());

        ServerData listed = minecraft.getCurrentServer();
        if (listed == null)
            return WorldId.UNKNOWN;
        return switch (listed.type())
        {
            case LAN -> WorldId.lan(listed.name, listed.ip);
            case REALM -> WorldId.realm(listed.name, listed.ip);
            case OTHER -> WorldId.server(listed.ip);
        };
    }

    private WorldKey() {}
}
