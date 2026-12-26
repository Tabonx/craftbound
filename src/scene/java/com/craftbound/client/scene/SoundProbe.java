package com.craftbound.client.scene;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

import net.minecraft.client.resources.sounds.SoundInstance;

// Hears what the game would play, though scenes are muted.
public final class SoundProbe
{
    private static final Set<String> HEARD = new LinkedHashSet<>();

    public static void hear(SoundInstance sound)
    {
        HEARD.add(sound.getLocation().getPath());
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
