package com.craftbound.client.scene;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;

import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.narration.ScreenNarrationCollector;
import net.minecraft.client.gui.screens.Screen;

// Reads what the narrator would say about the open screen. The narrator itself is off in scenes.
final class NarratorProbe
{
    static List<String> says(Screen screen)
    {
        ScreenNarrationCollector narration = new ScreenNarrationCollector();
        narration.update(output -> describe(screen, output));
        return List.of(narration.collectNarrationText(true).split("\\. |\\n"));
    }

    private static void describe(Screen screen, NarrationElementOutput output)
    {
        try
        {
            Method update = Screen.class.getDeclaredMethod("updateNarrationState", NarrationElementOutput.class);
            update.setAccessible(true);
            update.invoke(screen, output);
        }
        catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException e)
        {
            throw new IllegalStateException(e);
        }
    }

    private NarratorProbe() {}
}
