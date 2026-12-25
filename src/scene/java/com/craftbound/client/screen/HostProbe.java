package com.craftbound.client.screen;

import net.minecraft.client.gui.screens.Screen;

public final class HostProbe
{
    // Whether the book stands in the screen's place, because the window has no room for both.
    public static boolean covers(Screen screen)
    {
        return BookScreens.host != null && BookScreens.host.on(screen) && BookScreens.host.overlay;
    }

    // Every kind of screen is new again, as in a game just started.
    public static void forgetSides()
    {
        BookScreens.sides = new ScreenSides();
    }

    private HostProbe() {}
}
