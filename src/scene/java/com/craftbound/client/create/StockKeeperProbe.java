package com.craftbound.client.create;

import java.util.ArrayList;
import java.util.List;

import com.craftbound.client.book.Rect;
import com.craftbound.client.scene.Element;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.stockTicker.StockKeeperRequestScreen;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;

// The keeper paints its stock and orders itself, so none of them is a slot. The places are the ones
// StockKeeperRequestScreen draws them at.
public final class StockKeeperProbe
{
    private static final int CELL = 20;
    private static final int COLUMNS = 9;
    private static final int ITEMS_X = 24;
    private static final int STOCK_Y = 37;
    private static final int ORDER_ABOVE_BOTTOM = 72;
    private static final int CRAFTS_ABOVE_ORDER = 31;

    public static List<Element> elements(Screen screen, Rect bounds)
    {
        List<Element> found = new ArrayList<>();
        if (!(screen instanceof StockKeeperRequestScreen keeper))
            return found;
        int left = bounds.x() + ITEMS_X;
        int orders = bounds.bottom() - ORDER_ABOVE_BOTTOM;
        int crafts = bounds.x() + (bounds.width() - CELL * keeper.recipesToOrder.size()) / 2 + 1;
        // Stock sorted into categories has headings between its rows, so only plain stock is named.
        if (keeper.displayedItems.size() == 1)
            add("stock", keeper.displayedItems.get(0), left, bounds.y() + STOCK_Y, found);
        add("order", keeper.itemsToOrder, left, orders, found);
        add("craft", keeper.recipesToOrder, crafts, orders - CRAFTS_ABOVE_ORDER, found);
        found.add(Element.ofScreen("send", new Rect(bounds.x() + 143, bounds.bottom() - 39, 78, 18), ""));
        return found;
    }

    private static void add(String kind, List<? extends BigItemStack> stacks, int x, int y, List<Element> found)
    {
        for (int i = 0; i < stacks.size(); i++)
        {
            BigItemStack entry = stacks.get(i);
            found.add(Element.ofScreen(kind + ":" + BuiltInRegistries.ITEM.getKey(entry.stack.getItem()),
                    new Rect(x + i % COLUMNS * CELL, y + i / COLUMNS * CELL, CELL, CELL), String.valueOf(entry.count)));
        }
    }

    private StockKeeperProbe() {}
}
