package com.craftbound.client.screen;

import java.lang.ref.Reference;
import java.lang.ref.WeakReference;
import java.util.Optional;

import com.craftbound.client.session.ClientSession;
import com.craftbound.client.book.BookSession;
import com.craftbound.client.book.RecipeBookLayout;
import com.craftbound.client.jei.TransferHandlers;
import com.craftbound.client.screen.mixin.ContainerScreenAccessor;
import com.craftbound.client.screen.mixin.ImageButtonAccessor;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeUpdateListener;

// Puts the book on every screen that takes recipes. A recipe-book screen (player inventory,
// crafting table, furnace, smoker, blast furnace) has its vanilla toggle swapped for the book's, and
// places itself through its vanilla book, which RecipeBookComponentMixin answers for. A screen that
// takes recipes from JEI but has no recipe book, like Create's stock keeper, gets the book on the
// side where JEI would show its ingredient list, and ContainerScreenLayoutMixin moves it aside.
// Where the window is too narrow for both, the book hides the screen, as vanilla's does. Nothing here
// holds on to a screen once it closes.
public final class BookScreens
{
    static ScreenSides sides = new ScreenSides();
    private static final ClickCapture CAPTURE = new ClickCapture();
    static BookHost host = null;
    private static Reference<AbstractContainerScreen<?>> layingOut = new WeakReference<>(null);

    private BookScreens()
    {
    }

    private static boolean hosted(AbstractContainerScreen<?> screen)
    {
        return screen instanceof RecipeUpdateListener;
    }

    private static boolean docksBeside(AbstractContainerScreen<?> screen)
    {
        return !hosted(screen) && TransferHandlers.acceptsRecipes(screen.getMenu());
    }

    // Every container screen starts laying itself out here, before a recipe-book screen asks its book
    // where to stand. A screen beside the book is told the width that centers it beside the book,
    // taken from the window: a screen rebuilt without a resize keeps the width it was given.
    public static void layingOut(AbstractContainerScreen<?> screen, int imageWidth)
    {
        layingOut = new WeakReference<>(screen);
        if (docksBeside(screen))
            screen.width = RecipeBookLayout.screenWidthFor(Minecraft.getInstance().getWindow().getGuiScaledWidth(),
                    imageWidth, sides.gap(screen), sides.of(screen).right(), open(screen));
    }

    public static int hostedLeftPos(int width, int imageWidth)
    {
        AbstractContainerScreen<?> screen = layingOut.get();
        return screen == null
                ? RecipeBookLayout.leftPos(width, imageWidth, RecipeBookLayout.GAP, 0, false)
                : RecipeBookLayout.leftPos(width, imageWidth, sides.gap(screen), sides.of(screen).right(),
                        open(screen));
    }

    private static boolean open(AbstractContainerScreen<?> screen)
    {
        return BookSession.of(screen.getMenu()).isOpen();
    }

    public static void init(Screen screen, BookHost.Widgets widgets)
    {
        if (!(screen instanceof AbstractContainerScreen<?> container))
            return;
        host = null;
        sides.laidOut();
        if (hosted(container))
            host = attachHosted(container, widgets);
        else if (docksBeside(container))
            host = BookHost.attach(container, widgets, sides, null);
    }

    private static BookHost attachHosted(AbstractContainerScreen<?> screen, BookHost.Widgets widgets)
    {
        ImageButton vanillaToggle = findRecipeButton(widgets);
        if (vanillaToggle == null)
        {
            // A mod took the toggle away, and the book with it. The screen made room for the book
            // all the same, so it is put back in the middle.
            ((ContainerScreenAccessor) screen).craftbound$setLeftPos((screen.width - BookHost.bounds(screen).width()) / 2);
            return null;
        }
        boolean focused = screen.getFocused() == vanillaToggle;
        widgets.remove().accept(vanillaToggle);
        BookHost attached = BookHost.attach(screen, widgets, sides, vanillaToggle);
        if (focused)
            attached.focusToggle();
        return attached;
    }

    private static ImageButton findRecipeButton(BookHost.Widgets widgets)
    {
        for (GuiEventListener listener : widgets.listeners())
        {
            if (listener instanceof ImageButton button
                    && isRecipeButton(((ImageButtonAccessor) button).craftbound$getSprites()))
                return button;
        }
        return null;
    }

    // Known by its icon, which no other button on these screens wears. A mod's own book may pair it
    // with another highlighted sprite, and a button that draws itself may have none at all.
    static boolean isRecipeButton(WidgetSprites sprites)
    {
        return sprites != null && RecipeBookComponent.RECIPE_BUTTON_SPRITES.enabled().equals(sprites.enabled());
    }

    public static void closing(Screen screen)
    {
        ClientSession.screenClosed(screen);
        if (on(screen).isPresent())
            host = null;
    }

    static void focusToggle(Screen screen)
    {
        on(screen).ifPresent(BookHost::focusToggle);
    }

    private static Optional<BookHost> on(Screen screen)
    {
        return Optional.ofNullable(host).filter(attached -> attached.on(screen));
    }

    public static boolean renderInstead(Screen screen, GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
    {
        return on(screen).filter(attached -> attached.renderInstead(graphics, mouseX, mouseY, partialTick)).isPresent();
    }

    public static void renderAfter(Screen screen, GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
    {
        on(screen).ifPresent(attached ->
        {
            attached.renderAfter(graphics, mouseX, mouseY, partialTick);
            attached.learnSides(sides);
        });
    }

    public static void tick()
    {
        Screen screen = Screens.current();
        if (sides.relayoutDue(screen) && on(screen).filter(attached -> attached.misplaced(sides)).isPresent())
            Screens.rebuild(screen);
        on(screen).ifPresent(BookHost::tick);
    }

    public static boolean press(Screen screen, double mouseX, double mouseY, int button, boolean doubleClick)
    {
        boolean taken = on(screen).filter(attached -> attached.press(mouseX, mouseY, button, doubleClick)).isPresent();
        if (taken)
            CAPTURE.take();
        return taken;
    }

    public static boolean release()
    {
        return CAPTURE.release();
    }

    public static boolean drag()
    {
        return CAPTURE.holding();
    }

    public static void opening()
    {
        CAPTURE.reset();
    }

    public static boolean scroll(Screen screen, double mouseX, double mouseY, double scrollX, double scrollY)
    {
        return on(screen).filter(attached -> attached.scroll(mouseX, mouseY, scrollX, scrollY)).isPresent();
    }

    public static boolean keyPressed(Screen screen, int keyCode, int scanCode, int modifiers)
    {
        return on(screen).filter(attached -> attached.keyPressed(keyCode, scanCode, modifiers)).isPresent();
    }

    public static boolean keyUnused(Screen screen, int keyCode, int scanCode, int modifiers)
    {
        return on(screen).filter(attached -> attached.keyUnused(keyCode, scanCode, modifiers)).isPresent();
    }

    public static boolean charTyped(Screen screen, int codePoint)
    {
        return on(screen).filter(attached -> attached.charTyped(codePoint)).isPresent();
    }

    public static boolean isSearching(Screen screen)
    {
        return on(screen).filter(BookHost::searching).isPresent();
    }
}
