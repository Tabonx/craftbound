package com.craftbound.client.storage;

import java.nio.file.Path;
import java.util.Optional;
import java.util.regex.Pattern;

// Which save or server client-side data belongs to. A save is known by its folder, which no other
// save shares and which survives renaming the world. A world opened to LAN and a Realm are known by
// their name, as they rarely open at the same address twice. What earlier versions used instead is kept
// as the legacy key, so a store can take that entry over.
public record WorldId(String key, Optional<String> legacyKey)
{
    public static final WorldId UNKNOWN = new WorldId("unknown", Optional.empty());

    // How the game announces a world that a player opened. A dedicated server announces its message of
    // the day instead, and has an address that lasts.
    private static final Pattern OPENED_BY_PLAYER = Pattern.compile("\\w+ - .*");

    public static WorldId save(Path folder, String levelName)
    {
        return new WorldId("save/" + folder.toAbsolutePath().normalize().getFileName(),
                Optional.of("world/" + levelName));
    }

    public static WorldId server(String address)
    {
        return new WorldId("server/" + address, Optional.empty());
    }

    public static WorldId lan(String announced, String address)
    {
        WorldId server = server(address);
        return OPENED_BY_PLAYER.matcher(announced).matches()
                ? new WorldId("lan/" + announced, Optional.of(server.key()))
                : server;
    }

    public static WorldId realm(String name, String address)
    {
        return new WorldId("realm/" + name, Optional.of(server(address).key()));
    }
}
