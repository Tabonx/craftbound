package com.craftbound.client.book;

// Where everything on the book's page sits, for a page at (x, y) of the given size. Mirrors vanilla's
// RecipeBookPage. While a recipe is shown the page is wider, and what stands at its edges keeps its
// distance from them.
public record BookGeometry(int x, int y, int width, int height)
{
    public static final int WIDTH = RecipeBookLayout.BOOK_WIDTH;
    public static final int HEIGHT = RecipeBookLayout.BOOK_HEIGHT;

    static final int GRID_X = 11;
    static final int GRID_Y = 31;
    static final int SEARCH_X = 25;
    static final int SEARCH_Y = 13;
    static final int SEARCH_W = 81;
    static final int SEARCH_H = 14;
    // Vanilla's own filter spot right of the search field, where the texture leaves clean parchment.
    private static final int BUTTON_Y = 12;
    private static final int FILTER_X = 110;
    static final int BUTTON_W = 26;
    static final int BUTTON_H = 16;
    private static final int BUTTON_MARGIN = WIDTH - FILTER_X - BUTTON_W;
    static final int BOOKMARK_W = 16;
    private static final int BUTTON_GAP = 2;
    static final int ARROW_W = 12;
    static final int ARROW_H = 17;
    // Half the room vanilla leaves between its page arrows, and the least on either side of a label.
    private static final int PAGER_HALF = 21;
    private static final int PAGER_GAP = 6;
    private static final int CARRIED_GAP = 4;
    private static final int ARROW_Y = 137;
    static final int BACK_X = 8;
    private static final int BACK_Y = SEARCH_Y - 2;
    private static final int TITLE_GAP = 3;
    static final int FRAME = 4;
    private static final int BODY_X = 8;
    private static final int BODY_Y = 30;

    // The browsing page keeps its right edge at `right`; a recipe page widens left from there.
    public static BookGeometry anchored(int right, int top, int height, boolean recipe)
    {
        int width = recipe ? RecipeBookLayout.recipeWidth(right) : WIDTH;
        return new BookGeometry(right - width, top, width, height);
    }

    public Rect bounds()
    {
        return new Rect(x, y, width, height);
    }

    public Rect search()
    {
        return new Rect(x + SEARCH_X, y + SEARCH_Y, SEARCH_W, SEARCH_H);
    }

    public Rect filter()
    {
        return new Rect(x + FILTER_X, y + BUTTON_Y, BUTTON_W, BUTTON_H);
    }

    public Rect place()
    {
        return new Rect(x + width - BUTTON_MARGIN - BUTTON_W, y + BUTTON_Y, BUTTON_W, BUTTON_H);
    }

    // Left of the place button while it shows, at the edge otherwise.
    public Rect bookmark(boolean placeShown)
    {
        Rect place = place();
        int right = placeShown ? place.x() - BUTTON_GAP : place.right();
        return new Rect(right - BOOKMARK_W, place.y(), BOOKMARK_W, BUTTON_H);
    }

    public Rect back()
    {
        return new Rect(x + BACK_X, y + BACK_Y, ARROW_W, ARROW_H);
    }

    // Between the back arrow and the buttons.
    public Rect title(boolean placeShown)
    {
        Rect back = back();
        int left = back.right() + TITLE_GAP;
        return new Rect(left, back.y(), bookmark(placeShown).x() - TITLE_GAP - left, back.height());
    }

    // Everything inside the book's outer edge.
    public Rect page()
    {
        return new Rect(x + FRAME, y + FRAME, width - 2 * FRAME, height - 2 * FRAME);
    }

    public int pagerY()
    {
        return y + height - (HEIGHT - ARROW_Y);
    }

    // The page arrows and the middle of the label between them.
    public record Pager(Rect back, int center, Rect forward) {}

    // A label too wide for vanilla's room moves the arrows apart, and a toggle the page carries, as wide
    // as `carried` or 0 without one, moves all three right where they would reach it.
    public Pager pager(int labelWidth, int carried)
    {
        int half = Math.max(PAGER_HALF, (labelWidth + 1) / 2 + PAGER_GAP);
        int taken = carried == 0 ? 0 : GRID_X + carried + CARRIED_GAP;
        int center = x + Math.max(width / 2, taken + ARROW_W + half);
        return new Pager(new Rect(center - half - ARROW_W, pagerY(), ARROW_W, ARROW_H), center,
                new Rect(center + half, pagerY(), ARROW_W, ARROW_H));
    }

    public Rect body()
    {
        return new Rect(x + BODY_X, y + BODY_Y, width - 2 * BODY_X, pagerY() - y - BODY_Y - 4);
    }

    public int gridX()
    {
        return x + GRID_X;
    }

    public int gridY()
    {
        return y + GRID_Y;
    }

    // Where a toggle the page carries goes: its bottom-left corner, level with the pager.
    public int carriedX()
    {
        return x + GRID_X;
    }

    public int carriedY(int toggleHeight)
    {
        return pagerY() + (ARROW_H - toggleHeight) / 2;
    }
}
