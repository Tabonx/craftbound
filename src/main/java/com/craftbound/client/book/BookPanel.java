package com.craftbound.client.book;

import net.minecraft.client.gui.GuiGraphics;

// One of the book's two states, browsing the grid or reading a recipe. Each has its own rail and its
// own idea of a page, and the book shell hands it what lands inside.
interface BookPanel
{
    void layout(BookGeometry geometry);

    BookRail rail();

    void selectTab(int index, int button);

    int page();

    int pages();

    void step(int delta);

    // The wheel over something on the panel that scrolls by itself. Anywhere else it turns the page.
    default boolean scroll(double mouseX, double mouseY, double scrollX, double scrollY)
    {
        return false;
    }

    void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick);

    PendingTooltip tooltip();

    boolean click(double mouseX, double mouseY, int button, boolean doubleClick);
}
