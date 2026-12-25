package com.craftbound.client.scene;

import java.util.ArrayList;
import java.util.List;

import com.craftbound.client.book.BookProbe;
import com.craftbound.client.book.RecipeBookToggleButton;
import com.craftbound.client.book.RecipeBookWidget;
import com.craftbound.client.book.Rect;
//? if create {
import com.craftbound.client.create.StockKeeperProbe;
//?}
import com.craftbound.client.jei.ScreenAreas;
import com.craftbound.client.screen.HostProbe;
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
            probe.addWidgets(screen);
        if (HostProbe.covers(screen))
            probe.elements.removeIf(element -> element.owner() == Element.Owner.SCREEN);
        else if (screen instanceof AbstractContainerScreen<?> container)
            probe.addContents(container);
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
                elements.add(button(widget));
            if (child instanceof ContainerEventHandler nested)
                addWidgets(nested);
        }
    }

    private static Element button(AbstractWidget widget)
    {
        Rect area = new Rect(widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight());
        String label = widget.active ? "" : "disabled";
        return widget instanceof RecipeBookToggleButton
                ? Element.ofBook("toggle", area, label)
                : Element.ofScreen("button:" + Element.slug(widget.getMessage().getString()), area, label);
    }

    private void addContents(AbstractContainerScreen<?> screen)
    {
        var place = (ContainerScreenAccessor) screen;
        Rect bounds = new Rect(place.craftbound$getLeftPos(), place.craftbound$getTopPos(),
                place.craftbound$getImageWidth(), place.craftbound$getImageHeight());
        elements.add(new Element("screen", bounds, "", Element.Owner.FRAME));
        for (var slot : screen.getMenu().slots)
        {
            ItemStack stack = slot.getItem();
            Rect area = new Rect(bounds.x() + slot.x, bounds.y() + slot.y, 16, 16);
            // A screen that wants a slot only for its menu puts it far outside the window.
            if (slot.isActive() && area.right() > 0)
                elements.add(Element.ofScreen("slot:" + slot.index, area, stack.isEmpty()
                        ? EMPTY
                        : stack.getCount() + " " + BuiltInRegistries.ITEM.getKey(stack.getItem())));
        }
        // The tabs and toolbars a mod draws beside its screen. An area from the window's very edge is
        // more a wish than a thing: the stock keeper claims all the room its keeper stands in.
        for (var area : ScreenAreas.exclusionAreas(screen))
            if (area.getX() > 0)
                elements.add(Element.ofScreen("reserved", new Rect(area.getX(), area.getY(), area.getWidth(),
                        area.getHeight()), ""));
        //? if create {
        if (Stage.modPresent("create"))
            elements.addAll(StockKeeperProbe.elements(screen, bounds));
        //?}
    }

    // Null where the screen has none.
    static RecipeBookWidget book()
    {
        return Screens.current() == null ? null : Screens.current().children().stream()
                .filter(RecipeBookWidget.class::isInstance).map(RecipeBookWidget.class::cast).findFirst().orElse(null);
    }

    static List<String> layoutProblems()
    {
        var window = Minecraft.getInstance().getWindow();
        return LayoutCheck.problems(new Rect(0, 0, window.getGuiScaledWidth(), window.getGuiScaledHeight()),
                read().elements);
    }

    boolean has(String name)
    {
        return elements.stream().anyMatch(element -> element.name().equals(name));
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
