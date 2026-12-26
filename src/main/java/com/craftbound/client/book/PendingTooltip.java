package com.craftbound.client.book;

import java.util.List;
import java.util.function.Supplier;

import com.craftbound.client.compat.Canvas;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

// The tooltip a part of the book wants drawn this frame, held until the screen is done so it covers
// the screen's own slots as well, and what the narrator reads there.
@FunctionalInterface
interface PendingTooltip extends NarratableEntry
{
    Component CLICK = Component.translatable("narration.button.usage.hovered");
    PendingTooltip NONE = (graphics, font, mouseX, mouseY) -> { };

    void draw(GuiGraphics graphics, Font font, int mouseX, int mouseY);

    static PendingTooltip of(Component text)
    {
        PendingTooltip tooltip = (graphics, font, mouseX, mouseY) ->
                Canvas.tooltip(graphics, font, text, mouseX, mouseY);
        return tooltip.narrated(AbstractWidget.wrapDefaultNarrationMessage(text), CLICK);
    }

    static PendingTooltip lines(Supplier<List<Component>> lines)
    {
        return (graphics, font, mouseX, mouseY) -> graphics.renderComponentTooltip(font, lines.get(), mouseX, mouseY);
    }

    default PendingTooltip narrated(Component title, Component... usage)
    {
        PendingTooltip tooltip = this;
        return new PendingTooltip()
        {
            @Override
            public void draw(GuiGraphics graphics, Font font, int mouseX, int mouseY)
            {
                tooltip.draw(graphics, font, mouseX, mouseY);
            }

            @Override
            public NarrationPriority narrationPriority()
            {
                return NarrationPriority.HOVERED;
            }

            @Override
            public void updateNarration(NarrationElementOutput output)
            {
                output.add(NarratedElementType.TITLE, title);
                output.add(NarratedElementType.USAGE, usage);
            }
        };
    }

    @Override
    default NarrationPriority narrationPriority()
    {
        return NarrationPriority.NONE;
    }

    @Override
    default void updateNarration(NarrationElementOutput output)
    {
    }
}
