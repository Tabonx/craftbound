package com.craftbound.client.scene;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

import net.minecraft.client.Minecraft;

// Hears what the game plays, though scenes are muted.
final class SoundProbe
{
    private static final Set<String> HEARD = new LinkedHashSet<>();

    static void listen()
    {
        Minecraft.getInstance().getSoundManager()
                .addListener((sound, events, range) -> HEARD.add(sound.getLocation().getPath()));
    }

    static void forget()
    {
        HEARD.clear();
    }

    static Collection<String> heard()
    {
        return HEARD;
    }

    private SoundProbe() {}
}
