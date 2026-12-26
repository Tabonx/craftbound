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
import com.craftbound.client.progression.RecipeUnlockToast;
import com.craftbound.client.screen.HostProbe;
import com.craftbound.client.screen.Screens;
import com.craftbound.client.screen.mixin.ContainerScreenAccessor;
import com.craftbound.client.upgrade.BookUpgradeToast;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

// What the open screen shows, as text: lines of state and everything a scene can point at.
record ScreenProbe(List<String> state, List<Element> elements)
{
    private static final String EMPTY = "empty";
    private static final String TOOLTIP = "tooltip";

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
            NarratorProbe.says(screen).forEach(sentence -> probe.state.add("says " + sentence));
        }
        if (HostProbe.covers(screen))
            probe.elements.removeIf(element -> element.owner() == Element.Owner.SCREEN);
        else if (screen instanceof AbstractContainerScreen<?> container)
            probe.addContents(container);
        probe.addPopups();
        return new ScreenProbe(probe.state, Element.numbered(probe.elements));
    }

    private void addPopups()
    {
        var game = Minecraft.getInstance();
        if (!TooltipProbe.shown().isEmpty())
            state.add(TOOLTIP + " " + TooltipProbe.shown());
        SoundProbe.heard().forEach(sound -> state.add("heard " + sound));
        if (game.getToasts().getToast(RecipeUnlockToast.class, Toast.NO_TOKEN) != null)
            state.add("toast recipes unlocked");
        if (game.getToasts().getToast(BookUpgradeToast.class, Toast.NO_TOKEN) != null)
            state.add("toast lens bound");
        if (game.player != null && !game.player.containerMenu.getCarried().isEmpty())
            state.add("carrying " + named(game.player.containerMenu.getCarried()));
    }

    private static String named(ItemStack stack)
    {
        return stack.getCount() + " " + BuiltInRegistries.ITEM.getKey(stack.getItem());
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
        String label = !widget.active ? "disabled" : widget.isFocused() ? "focused" : "";
        return widget instanceof RecipeBookToggleButton
                ? Element.ofBook("toggle", area, label)
                : Element.ofScreen("button:" + buttonName(widget), area, label);
    }

    // One that shows only a picture goes by its class.
    private static String buttonName(AbstractWidget widget)
    {
        String slug = Element.slug(widget.getMessage().getString());
        return slug.isEmpty() ? widget.getClass().getSimpleName() : slug;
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
                        : named(stack)));
        }
        // The tabs and toolbars a mod draws beside its screen. An area from the window's very edge is
        // more a wish than a thing: the stock keeper claims all the room its keeper stands in.
        // Mekanism reports every widget that sticks out, the book's included.
        for (var claimed : ScreenAreas.exclusionAreas(screen))
        {
            Rect area = new Rect(claimed.getX(), claimed.getY(), claimed.getWidth(), claimed.getHeight());
            if (area.x() > 0 && elements.stream().noneMatch(element -> element.area().equals(area)))
                elements.add(Element.ofScreen("reserved", area, LayoutCheck.inside(window(), area) ? "" : "cut off"));
        }
        //? if create {
        if (Stage.modPresent("create", Stage.ANY_VERSION))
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
        List<String> problems = new ArrayList<>(LayoutCheck.problems(window(), read().elements));
        if (TooltipProbe.strays())
            problems.add("the tooltip is away from the cursor");
        return problems;
    }

    private static Rect window()
    {
        var window = Minecraft.getInstance().getWindow();
        return new Rect(0, 0, window.getGuiScaledWidth(), window.getGuiScaledHeight());
    }

    boolean has(String name)
    {
        return elements.stream().anyMatch(element -> element.goesBy(name));
    }

    Element find(String name)
    {
        return elements.stream().filter(element -> element.goesBy(name)).findFirst()
                .orElseThrow(() -> new SceneFailure("nothing on screen is named '" + name + "'"));
    }

    // An element by name whose label holds every further word, the tooltip likewise, or a whole line of the state.
    boolean shows(List<String> words)
    {
        return state.contains(String.join(" ", words))
                || words.get(0).equals(TOOLTIP) && state.stream().anyMatch(line -> line.startsWith(TOOLTIP)
                        && words.stream().skip(1).allMatch(line::contains))
                || elements.stream().anyMatch(element -> element.goesBy(words.get(0))
                        && words.stream().skip(1).allMatch(element::says));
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
