package com.craftbound.client.scene;

import java.util.List;

import com.craftbound.client.scene.mixin.TextTooltipAccessor;

import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;

// Reads the tooltip in the last frame. Nothing keeps it, it is only ever drawn.
final class TooltipProbe
{
    private static StringBuilder drawing = new StringBuilder();
    private static String shown = "";

    static void drawn(List<ClientTooltipComponent> parts)
    {
        for (ClientTooltipComponent part : parts)
        {
            if (!(part instanceof TextTooltipAccessor line))
                continue;
            line.craftbound$getText().accept((position, style, character) ->
            {
                drawing.appendCodePoint(character);
                return true;
            });
            drawing.append(' ');
        }
    }

    static void frameDrawn()
    {
        shown = drawing.toString().strip();
        drawing = new StringBuilder();
    }

    // All its lines in one, empty for none.
    static String shown()
    {
        return shown;
    }

    private TooltipProbe() {}
}
