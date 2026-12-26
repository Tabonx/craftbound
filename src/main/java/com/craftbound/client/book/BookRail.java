package com.craftbound.client.book;

import java.util.List;

import com.craftbound.client.compat.Canvas;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

// The tab rail protruding from the book's left edge, mirroring vanilla's recipe-book category
// tabs. Used twice: recipe categories while a recipe is open, bookmarks while browsing. Owns its
// scroll offset and hit-testing; the host supplies the tabs and decides what a click means.
public final class BookRail
{
    public static final int TAB_W = 35;
    public static final int TAB_H = 27;
    public static final int TAB_X = -30;
    public static final int TAB_TOP = 3;
    private static final int TAB_SELECTED_SHIFT = 2;
    private static final int TAB_ICON_DX = 9;
    private static final int TAB_ICON_DY = 5;
    static final int ARROW_H = 11;
    private static final int GLYPH_W = 11;
    private static final int GLYPH_H = 7;
    // Where the arrow sits in the 32x32 sprites of vanilla's resource pack list.
    private static final int GLYPH_U = 18;
    private static final int UP_V = 5;
    private static final int DOWN_V = 20;
    private static final WidgetSprites UP = arrowTextures("move_up");
    private static final WidgetSprites DOWN = arrowTextures("move_down");

    private static final WidgetSprites TAB_SPRITES = new WidgetSprites(
            ResourceLocation.withDefaultNamespace("recipe_book/tab"),
            ResourceLocation.withDefaultNamespace("recipe_book/tab_selected"));

    public interface Tab
    {
        void drawIcon(GuiGraphics graphics, int x, int y);

        Component title();

        default List<Component> tooltip()
        {
            return List.of(title());
        }
    }

    List<? extends Tab> tabs = List.of();
    int selected = -1;
    int offset = 0;
    private int x;
    private int y;
    RailLayout layout = new RailLayout(RecipeBookLayout.BOOK_HEIGHT);
    private Tab hovered = null;
    final UnlockHighlights<Tab> swelling = new UnlockHighlights<>();

    public void setPosition(int x, int y, int height)
    {
        this.x = x;
        this.y = y;
        this.layout = new RailLayout(height);
        this.offset = layout.clampOffset(offset, tabs.size());
    }

    public void setTabs(List<? extends Tab> tabs, int selected)
    {
        this.tabs = tabs;
        this.selected = selected;
        this.offset = layout.clampOffset(offset, tabs.size());
    }

    public void showTab(int index)
    {
        selected = index;
        offset = layout.offsetShowing(index, offset, tabs.size());
    }

    public void scroll(int delta)
    {
        offset = layout.clampOffset(offset + delta, tabs.size());
    }

    public Tab hovered()
    {
        return hovered;
    }

    public void swell(Tab tab)
    {
        swelling.start(tab);
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
    {
        int over = tabAt(mouseX, mouseY);
        hovered = over < 0 ? null : tabs.get(over);
        swelling.advance(partialTick);
        int visible = layout.visibleTabs(tabs.size());
        for (int row = 0; row < visible; row++)
        {
            int index = offset + row;
            int tabX = tabX(index);
            int tabY = tabY(row);
            Tab tab = tabs.get(index);

            boolean swells = swelling.active(tab);
            if (swells)
                Canvas.scaleAbout(graphics, tabX + 8, tabY + 12, 1f, swelling.scale(tab));
            Canvas.sprite(graphics, TAB_SPRITES.get(true, index == selected), tabX, tabY, TAB_W, TAB_H);
            tab.drawIcon(graphics, tabX + TAB_ICON_DX, tabY + TAB_ICON_DY);
            if (swells)
                Canvas.pop(graphics);
        }

        if (layout.paged(tabs.size()))
        {
            if (offset > 0)
                drawArrow(graphics, UP, UP_V, upArrow(), mouseX, mouseY);
            if (offset < layout.maxOffset(tabs.size()))
                drawArrow(graphics, DOWN, DOWN_V, downArrow(), mouseX, mouseY);
        }
    }

    // The tab index under the mouse, or -1. Ignores the pager arrow rows.
    public int tabAt(double mouseX, double mouseY)
    {
        int visible = layout.visibleTabs(tabs.size());
        for (int row = 0; row < visible; row++)
            if (tabArea(row).contains(mouseX, mouseY))
                return offset + row;
        return -1;
    }

    // +1 for the down pager, -1 for the up pager, 0 if neither was clicked.
    public int arrowAt(double mouseX, double mouseY)
    {
        if (!layout.paged(tabs.size()))
            return 0;
        if (upArrow().contains(mouseX, mouseY) && offset > 0)
            return -1;
        if (downArrow().contains(mouseX, mouseY) && offset < layout.maxOffset(tabs.size()))
            return 1;
        return 0;
    }

    public boolean isOver(double mouseX, double mouseY)
    {
        int visible = layout.visibleTabs(tabs.size());
        int height = tabTop() - TAB_TOP + visible * pitch() + (layout.paged(tabs.size()) ? ARROW_H : 0);
        return new Rect(x + TAB_X, y + TAB_TOP, -TAB_X, height).contains(mouseX, mouseY);
    }

    private static WidgetSprites arrowTextures(String name)
    {
        String path = "textures/gui/sprites/transferable_list/" + name;
        return new WidgetSprites(ResourceLocation.withDefaultNamespace(path + ".png"),
                ResourceLocation.withDefaultNamespace(path + "_highlighted.png"));
    }

    private static void drawArrow(GuiGraphics graphics, WidgetSprites textures, int v, Rect area,
            int mouseX, int mouseY)
    {
        Canvas.texture(graphics, textures.get(true, area.contains(mouseX, mouseY)),
                area.x() + (area.width() - GLYPH_W) / 2, area.y() + (area.height() - GLYPH_H) / 2, GLYPH_W, GLYPH_H,
                GLYPH_U, v, GLYPH_W, GLYPH_H, 32, 32);
    }

    private int pitch()
    {
        return layout.pitch(tabs.size());
    }

    private int tabTop()
    {
        return TAB_TOP + (layout.paged(tabs.size()) ? ARROW_H : 0);
    }

    // What of the tab sticks out of the book.
    Rect tabArea(int row)
    {
        int tabX = tabX(offset + row);
        return new Rect(tabX, tabY(row), x - tabX, pitch());
    }

    private int tabX(int index)
    {
        return x + TAB_X - (index == selected ? TAB_SELECTED_SHIFT : 0);
    }

    private int tabY(int row)
    {
        return y + tabTop() + row * pitch();
    }

    Rect upArrow()
    {
        return new Rect(x + TAB_X, y + TAB_TOP, -TAB_X, ARROW_H);
    }

    Rect downArrow()
    {
        return new Rect(x + TAB_X, downArrowY(), -TAB_X, ARROW_H);
    }

    private int downArrowY()
    {
        return y + tabTop() + layout.visibleTabs(tabs.size()) * pitch();
    }
}
