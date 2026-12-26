package com.craftbound.client.book;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import com.craftbound.client.compat.Canvas;
import com.craftbound.client.compat.Input;
import com.craftbound.client.compat.LooseWidget;
import com.craftbound.client.integration.MenuBinding;
import com.craftbound.client.jei.BookIngredient;
import com.craftbound.client.jei.BookRecipes;
import com.craftbound.client.jei.InformationPage;
import com.craftbound.client.jei.JeiSession;
import com.craftbound.client.jei.RecipeGroup;
import com.craftbound.client.progression.Progression;

import mezz.jei.api.recipe.RecipeIngredientRole;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceLocation;

// The recipe book as a real screen widget, so it renders in order and receives clicks, scroll and
// typed characters. A shell over its two states, browsing and reading a recipe: it lays them out,
// draws the page and the pager they share, and hands each the input that lands on it. Every hit
// test is answered from what the book shows now, never from what the last frame drew.
public final class RecipeBookWidget extends LooseWidget
{
    private static final ResourceLocation BACKGROUND =
            ResourceLocation.withDefaultNamespace("textures/gui/recipe_book.png");
    private static final WidgetSprites FORWARD_SPRITES = new WidgetSprites(
            ResourceLocation.withDefaultNamespace("recipe_book/page_forward"),
            ResourceLocation.withDefaultNamespace("recipe_book/page_forward_highlighted"));
    private static final WidgetSprites BACKWARD_SPRITES = new WidgetSprites(
            ResourceLocation.withDefaultNamespace("recipe_book/page_backward"),
            ResourceLocation.withDefaultNamespace("recipe_book/page_backward_highlighted"));
    // The book texture is plain between its search strip and its bottom border, so a taller book
    // repeats a slice from there.
    private static final int STRETCH_Y = 80;

    final BookState state;
    private final Runnable placed;
    private final CraftableTracker<Item> craftable = new CraftableTracker<>();
    final PlaceControl place = new PlaceControl();
    final BrowsePanel browse;
    final RecipePanel recipe;
    final ImageButton backButton;
    final ImageButton forwardButton;
    BookGeometry geometry;
    private int pagerCenter;
    private int right;
    private int top;
    // The toggle, when the screen has no place for it.
    private AbstractWidget carried = null;
    // The key that focused the search also types its letter, which does not belong in it.
    private boolean skipsLetter = false;
    private final WheelSteps wheel = new WheelSteps();

    // `placed` runs once a recipe went into the screen.
    public RecipeBookWidget(BookSession session, BookState state, BookCatalog catalog, Runnable placed)
    {
        super(0, 0, BookGeometry.WIDTH, BookGeometry.HEIGHT, Component.translatable("craftbound.recipebook.title"));
        this.state = state;
        this.placed = placed;
        browse = new BrowsePanel(session, state, craftable, catalog, this::open);
        recipe = new RecipePanel(state.recipes, catalog, place, this::showRecipes, this::back);
        backButton = new ImageButton(0, 0, BookGeometry.ARROW_W, BookGeometry.ARROW_H, BACKWARD_SPRITES,
                b -> panel().step(-1), Component.translatable("spectatorMenu.previous_page"));
        forwardButton = new ImageButton(0, 0, BookGeometry.ARROW_W, BookGeometry.ARROW_H, FORWARD_SPRITES,
                b -> panel().step(1), Component.translatable("spectatorMenu.next_page"));
        relayout();
    }

    public boolean isSearchFocused()
    {
        return visible && browse.search().isFocused();
    }

    // Only the grid has a search.
    public boolean focusSearch()
    {
        if (!visible || panel() != browse)
            return false;
        browse.search().setFocused(true);
        skipsLetter = true;
        return true;
    }

    public void blurSearch()
    {
        browse.search().setFocused(false);
    }

    public void bind(MenuBinding binding)
    {
        place.bind(binding);
        browse.bind(binding);
    }

    public void carry(AbstractWidget toggle)
    {
        carried = toggle;
        relayout();
    }

    // Puts the browsing book's right edge at `right`. The book grows left from there to show a recipe.
    public void anchor(int right, int top, int height)
    {
        this.right = right;
        this.top = top;
        setHeight(height);
        relayout();
    }

    BookPanel panel()
    {
        return state.recipes.isOpen() ? recipe : browse;
    }

    private void relayout()
    {
        geometry = BookGeometry.anchored(right, top, getHeight(), state.recipes.isOpen());
        super.setPosition(geometry.x(), geometry.y());
        setWidth(geometry.width());
        browse.layout(geometry);
        recipe.layout(geometry);
        place.layout(geometry);
        if (carried != null)
            carried.setPosition(geometry.carriedX(), geometry.carriedY(carried.getHeight()));
    }

    // Advances the shown recipe's own animations, JEI's cycling through the items an ingredient
    // stands for included. Holding shift stops the cycle, which is JEI's own behaviour.
    public void tick()
    {
        if (!visible)
            return;
        state.ticks++;
        closeStaleRecipe();
        browse.tick();
        place.tick();
        if (state.recipes.isOpen())
            state.recipes.current().tick();
    }

    private void sync()
    {
        closeStaleRecipe();
        browse.refresh();
        if (state.recipes.isOpen())
            state.recipes.replace(shown ->
                    InformationPage.fit(shown, geometry.body().width(), geometry.body().height()));
        place.show(state.recipes.isOpen() ? state.recipes.current() : null);
        placePager();
    }

    // Laid out for the last page's label, so the arrows stay put while the pages turn.
    private void placePager()
    {
        int pages = panel().pages();
        backButton.visible = forwardButton.visible = pages > 1;
        BookGeometry.Pager pager = geometry.pager(Minecraft.getInstance().font.width(pages + "/" + pages),
                carried == null ? 0 : carried.getWidth());
        backButton.setPosition(pager.back().x(), pager.back().y());
        forwardButton.setPosition(pager.forward().x(), pager.forward().y());
        pagerCenter = pager.center();
    }

    // A recipe built in a JEI run that has since ended is not shown or ticked on.
    private void closeStaleRecipe()
    {
        if (state.recipes.isOpen() && state.recipesGeneration != JeiSession.generation())
        {
            state.recipes.close();
            recipeChanged();
        }
    }

    // OUTPUT shows how the ingredient is made; INPUT shows where it is used and what is made in it.
    boolean showRecipes(BookIngredient ingredient, RecipeIngredientRole role)
    {
        List<RecipeGroup> groups = BookRecipes.groupsFor(ingredient, role, Progression.gate());
        if (groups.isEmpty())
            return false;
        browse.leave();
        state.recipes.open(groups, place.menuGroup(groups));
        state.recipesGeneration = JeiSession.generation();
        recipeChanged();
        return true;
    }

    private void back()
    {
        state.recipes.back();
        recipeChanged();
    }

    private void recipeChanged()
    {
        recipe.syncRail();
        relayout();
    }

    // Shift-left-click places the item straight into the grid, or opens it like a plain click when
    // nothing can be placed.
    private void open(BookIngredient item, int button)
    {
        if (button != 1 && Input.shiftDown() && place.quickPlace(item))
            placed.run();
        else if (showRecipes(item, button == 1 ? RecipeIngredientRole.INPUT : RecipeIngredientRole.OUTPUT))
            BookSounds.click();
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
    {
        // An open variants panel takes every click, so nothing else may light up as if it would.
        int panelMouseX = mouseX;
        int panelMouseY = mouseY;
        if (browse.variantsOpen())
        {
            mouseX = -1;
            mouseY = -1;
        }

        sync();
        state.highlights.advance(partialTick);
        drawBackground(graphics);
        BookPanel panel = panel();
        // Tabs are drawn over the book, like vanilla's, their edge overlapping its left border.
        panel.render(graphics, mouseX, mouseY, partialTick);
        place.render(graphics, mouseX, mouseY, partialTick);
        renderPager(graphics, panel, mouseX, mouseY, partialTick);
        if (panel == browse)
            browse.renderVariants(graphics, panelMouseX, panelMouseY);
    }

    // A taller book repeats the texture's plain middle.
    private void drawBackground(GuiGraphics graphics)
    {
        int y = getY();
        int half = BookGeometry.HEIGHT / 2;
        drawBand(graphics, y, half, 0, half);
        if (getHeight() > BookGeometry.HEIGHT)
            drawBand(graphics, y + half, getHeight() - BookGeometry.HEIGHT, STRETCH_Y, 1);
        drawBand(graphics, y + getHeight() - half, half, half, half);
    }

    // Only what lies between the frame's two sides widens with the page, so the frame stays as sharp as
    // the screen's beside it. The recipe page covers what that stretches.
    private void drawBand(GuiGraphics graphics, int y, int height, int v, int regionHeight)
    {
        int side = BookGeometry.FRAME;
        int middle = BookGeometry.WIDTH - 2 * side;
        Canvas.texture(graphics, BACKGROUND, getX(), y, side, height, 1, 1 + v, side, regionHeight, 256, 256);
        Canvas.texture(graphics, BACKGROUND, getX() + side, y, getWidth() - 2 * side, height,
                1 + side, 1 + v, middle, regionHeight, 256, 256);
        Canvas.texture(graphics, BACKGROUND, getX() + getWidth() - side, y, side, height,
                1 + side + middle, 1 + v, side, regionHeight, 256, 256);
    }

    private void renderPager(GuiGraphics graphics, BookPanel panel, int mouseX, int mouseY, float partialTick)
    {
        Canvas.widget(backButton, graphics, mouseX, mouseY, partialTick);
        Canvas.widget(forwardButton, graphics, mouseX, mouseY, partialTick);
        if (panel.pages() <= 1)
            return;
        var font = Minecraft.getInstance().font;
        String label = (panel.page() + 1) + "/" + panel.pages();
        boolean browsing = panel == browse;
        graphics.drawString(font, label, pagerCenter - font.width(label) / 2, geometry.pagerY() + 5,
                browsing ? 0xFFFFFFFF : RecipePanel.TEXT_COLOR, browsing);
    }

    // Drawn after the whole screen (slots and their placeholder sprites) so the tooltip layers
    // don't interleave with the inventory's empty-slot icons.
    public void renderDeferredTooltip(GuiGraphics graphics, int mouseX, int mouseY)
    {
        if (!visible)
            return;
        tooltip().draw(graphics, Minecraft.getInstance().font, mouseX, mouseY);
    }

    private PendingTooltip tooltip()
    {
        BookRail.Tab tab = panel().rail().hovered();
        return tab == null
                ? panel().tooltip()
                : PendingTooltip.lines(tab::tooltip)
                        .narrated(Component.translatable("gui.narrate.tab", tab.title()), PendingTooltip.CLICK);
    }

    // Clicks reach the book from the host before the screen sees them (see click), never as a child
    // of the screen, which would offer them to its own widgets first.
    @Override
    protected boolean mousePressed(double mouseX, double mouseY, int button, boolean doubleClick)
    {
        return false;
    }

    public boolean click(double mouseX, double mouseY, int button, boolean doubleClick)
    {
        if (!visible)
            return false;
        sync();
        if (browse.clickVariants(mouseX, mouseY, button))
            return true;
        if (place.click(mouseX, mouseY, button))
        {
            if (place.button.active)
                placed.run();
            return true;
        }

        BookPanel panel = panel();
        if (railClicked(panel, mouseX, mouseY, button)
                || Input.click(backButton, mouseX, mouseY, button) || Input.click(forwardButton, mouseX, mouseY, button))
        {
            blurSearch();
            return true;
        }
        return panel.click(mouseX, mouseY, button, doubleClick) || isMouseOverBook(mouseX, mouseY);
    }

    private static boolean railClicked(BookPanel panel, double mouseX, double mouseY, int button)
    {
        BookRail rail = panel.rail();
        int arrow = rail.arrowAt(mouseX, mouseY);
        if (arrow != 0)
        {
            BookSounds.click();
            rail.scroll(arrow);
            return true;
        }
        int tab = rail.tabAt(mouseX, mouseY);
        if (tab < 0)
            return false;
        BookSounds.click();
        panel.selectTab(tab, button);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY)
    {
        if (!visible)
            return false;
        BookRail rail = panel().rail();
        if (rail.isOver(mouseX, mouseY))
        {
            rail.scroll(wheel.turn(scrollY));
            return true;
        }
        if (!isMouseOverBook(mouseX, mouseY))
            return false;
        browse.closeVariants();
        if (!panel().scroll(mouseX, mouseY, scrollX, scrollY))
            panel().step(wheel.turn(scrollY));
        return true;
    }

    @Override
    protected boolean typed(int codePoint, int modifiers)
    {
        if (skipsLetter)
        {
            skipsLetter = false;
            return true;
        }
        return visible && Input.charTyped(browse.search(), codePoint, modifiers);
    }

    @Override
    protected boolean keyDown(int keyCode, int scanCode, int modifiers)
    {
        skipsLetter = false;
        if (!visible)
            return false;
        if (keyCode == 256) // let escape close the screen rather than being swallowed
            return false;
        if (Input.keyPressed(browse.search(), keyCode, scanCode, modifiers))
            return true;
        return browse.search().canConsumeInput();
    }

    // The book's clickable area is the page plus the rail beside it. Newer versions hand a click
    // only to the widget this reports as being under the cursor, so leaving the rail out of it makes
    // the ribbons unclickable.
    @Override
    public boolean isMouseOver(double mouseX, double mouseY)
    {
        return visible && (isMouseOverBook(mouseX, mouseY) || panel().rail().isOver(mouseX, mouseY));
    }

    private boolean isMouseOverBook(double mouseX, double mouseY)
    {
        return geometry.bounds().contains(mouseX, mouseY);
    }

    // The Tab key passes the book by, as it does vanilla's.
    @Override
    public ComponentPath nextFocusPath(FocusNavigationEvent event)
    {
        return null;
    }

    // The search while it is typed into, or else what the cursor is on.
    private Optional<NarratableEntry> narrated()
    {
        return Stream.of(tooltip(), browse.search(), place.button, backButton, forwardButton)
                .filter(entry -> !(entry instanceof AbstractWidget widget) || widget.visible)
                .filter(entry -> entry.narrationPriority() != NarrationPriority.NONE)
                .max(Comparator.comparing(NarratableEntry::narrationPriority));
    }

    @Override
    public NarrationPriority narrationPriority()
    {
        return visible && narrated().isPresent() ? NarrationPriority.HOVERED : NarrationPriority.NONE;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output)
    {
        narrated().ifPresent(entry -> entry.updateNarration(output));
    }
}
