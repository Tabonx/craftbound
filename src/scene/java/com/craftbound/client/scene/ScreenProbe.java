package com.craftbound.client.scene;

import java.util.ArrayList;
import java.util.List;

import com.craftbound.client.book.BookProbe;
import com.craftbound.client.book.RecipeBookToggleButton;
import com.craftbound.client.book.RecipeBookWidget;
import com.craftbound.client.book.Rect;
import com.craftbound.client.screen.Screens;
import com.craftbound.client.screen.mixin.ContainerScreenAccessor;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

// What the open screen shows, as text: lines of state and everything a scene can point at.
record ScreenProbe(List<String> state, List<Element> elements)
{
    private static final String EMPTY = "empty";

    static ScreenProbe read()
    {
        ScreenProbe probe = new ScreenProbe(new ArrayList<>(), new ArrayList<>());
        Screen screen = Screens.current();
        var window = Minecraft.getInstance().getWindow();
        probe.state.add("screen " + (screen == null ? "none" : screen.getClass().getSimpleName()));
        probe.state.add("size " + window.getGuiScaledWidth() + "x" + window.getGuiScaledHeight());
        if (screen != null)
        {
            probe.addWidgets(screen);
            if (screen instanceof AbstractContainerScreen<?> container)
                probe.addSlots(container);
        }
        return probe;
    }

    private void addWidgets(ContainerEventHandler parent)
    {
        for (GuiEventListener child : parent.children())
        {
            if (child instanceof RecipeBookWidget book)
            {
                state.addAll(BookProbe.state(book));
                elements.addAll(BookProbe.elements(book));
            }
            else if (child instanceof AbstractWidget widget && widget.visible)
                elements.add(new Element(child instanceof RecipeBookToggleButton
                        ? "toggle"
                        : "button:" + Element.slug(widget.getMessage().getString()),
                        new Rect(widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight()),
                        widget.active ? "" : "disabled"));
            if (child instanceof ContainerEventHandler nested)
                addWidgets(nested);
        }
    }

    private void addSlots(AbstractContainerScreen<?> screen)
    {
        var place = (ContainerScreenAccessor) screen;
        for (var slot : screen.getMenu().slots)
        {
            ItemStack stack = slot.getItem();
            elements.add(new Element("slot:" + slot.index,
                    new Rect(place.craftbound$getLeftPos() + slot.x, place.craftbound$getTopPos() + slot.y, 16, 16),
                    stack.isEmpty() ? EMPTY : stack.getCount() + " " + BuiltInRegistries.ITEM.getKey(stack.getItem())));
        }
    }

    Element find(String name)
    {
        return elements.stream().filter(element -> element.name().equals(name)).findFirst()
                .orElseThrow(() -> new SceneFailure("nothing on screen is named '" + name + "'"));
    }

    // An element by name whose label holds every further word, or a whole line of the state.
    boolean shows(List<String> words)
    {
        return state.contains(String.join(" ", words))
                || elements.stream().anyMatch(element -> element.name().equals(words.get(0))
                        && words.stream().skip(1).allMatch(element.label()::contains));
    }

    // Empty slots only pad the picture unless asked for.
    String describe(boolean everything)
    {
        List<String> lines = new ArrayList<>(state);
        elements.stream().filter(element -> everything || !element.label().equals(EMPTY))
                .forEach(element -> lines.add(element.toString()));
        return String.join("\n", lines) + "\n";
    }
}
