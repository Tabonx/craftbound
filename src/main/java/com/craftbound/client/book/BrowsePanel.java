package com.craftbound.client.book;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ObjIntConsumer;

import com.craftbound.client.compat.Canvas;
import com.craftbound.client.compat.Input;
import com.craftbound.client.integration.MenuBinding;
import com.craftbound.client.jei.BookIngredient;
import com.craftbound.client.jei.JeiSearch;
import com.craftbound.client.jei.JeiSession;
import com.craftbound.client.jei.VanillaRecipes;
import com.craftbound.client.progression.Progression;
import com.craftbound.progression.UnlockKey;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;

// The browsing state: a search field, the craftable filter, the ribbons choosing what fills the grid,
// the grid itself, and the panel listing an entry's variants.
final class BrowsePanel implements BookPanel
{
    private static final WidgetSprites FILTER = filterSprites("recipe_book/filter_");
    private static final WidgetSprites FURNACE_FILTER = filterSprites("recipe_book/furnace_filter_");
    private static final Component TOOLTIP_ALL = Component.translatable("gui.recipebook.toggleRecipes.all");
    private static final Component TOOLTIP_UNLOCKS_MORE =
            Component.translatable("craftbound.recipebook.unlocks_more").withStyle(ChatFormatting.GOLD);
    private static final Component TOOLTIP_VARIANTS = Component.translatable("gui.recipebook.moreRecipes");
    private static final Component NARRATED_VARIANTS = Component.translatable("narration.recipe.usage.more");
    private static final Component NOTHING_UNLOCKED = Component.translatable("craftbound.recipebook.empty");
    private static final Component NO_RECIPES = Component.translatable("craftbound.recipebook.empty.server");
    private static final int HINT_COLOR = 0xFFAAAAAA;
    private static final int HINT_MARGIN = 6;
    // How long an entry with variants shows each one, vanilla's own pace.
    private static final int VARIANT_TICKS = 30;
    private static final int ITEM_INSET = 4;

    private final BookSession session;
    private final BookState state;
    final CraftableTracker<Item> craftable;
    private final BookCatalog catalog;
    private final ObjIntConsumer<BookIngredient> open;
    private final EditBox search;
    private final BookRail rail = new BookRail();
    final VariantsOverlay variants = new VariantsOverlay();
    private List<BrowseTab> tabs = List.of();
    private BookGeometry geometry = BookGeometry.anchored(BookGeometry.WIDTH, 0, BookGeometry.HEIGHT, false);
    private PendingTooltip tooltip = PendingTooltip.NONE;
    private Component craftableTooltip = MenuBinding.CRAFTABLE;
    private WidgetSprites filterSprites = FILTER;
    private boolean opening = true;

    // `open` is told which item was clicked, and with which button.
    BrowsePanel(BookSession session, BookState state, CraftableTracker<Item> craftable, BookCatalog catalog,
            ObjIntConsumer<BookIngredient> open)
    {
        this.session = session;
        this.state = state;
        this.craftable = craftable;
        this.catalog = catalog;
        this.open = open;
        search = new EditBox(Minecraft.getInstance().font, 0, 0, BookGeometry.SEARCH_W, BookGeometry.SEARCH_H,
                Component.translatable("itemGroup.search"));
        search.setMaxLength(50);
        search.setTextColor(0xFFFFFFFF);
        search.setHint(Component.translatable("gui.recipebook.search_hint")
                .withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));
        search.setValue(JeiSearch.query());
        search.setResponder(this::searchChanged);
        syncTabs();
    }

    private static WidgetSprites filterSprites(String prefix)
    {
        return new WidgetSprites(
                ResourceLocation.withDefaultNamespace(prefix + "enabled"),
                ResourceLocation.withDefaultNamespace(prefix + "disabled"),
                ResourceLocation.withDefaultNamespace(prefix + "enabled_highlighted"),
                ResourceLocation.withDefaultNamespace(prefix + "disabled_highlighted"));
    }

    void bind(MenuBinding binding)
    {
        filterSprites = binding.furnace() ? FURNACE_FILTER : FILTER;
        craftable.bind(binding.craftable(), binding.version());
        craftableTooltip = binding.filterName();
    }

    @Override
    public void layout(BookGeometry geometry)
    {
        this.geometry = geometry;
        search.setPosition(geometry.search().x(), geometry.search().y());
        rail.setPosition(geometry.x(), geometry.y(), geometry.height());
        state.pager.fit(geometry.height());
    }

    EditBox search()
    {
        return search;
    }

    // Another search synced with JEI, such as the stock keeper's, may have changed it meanwhile.
    void tick()
    {
        String shared = JeiSearch.query();
        if (!search.isFocused() && !shared.equals(search.getValue()))
            search.setValue(shared);
    }

    // Fills the grid again when what it is filled from moved: the catalog, what is unlocked, or what
    // can be made. The last waits while the variants panel is open, since Create's stock changes all
    // the time and would close it under the cursor.
    void refresh()
    {
        int revision = catalog.refresh();
        Progression.refresh();
        boolean unlocksChanged = Progression.version() != state.unlocksVersion;
        boolean stale = revision != state.catalogRevision || unlocksChanged;
        if (revision != state.catalogRevision)
        {
            state.catalogRevision = revision;
            syncTabs();
            craftable.reload();
        }
        state.unlocksVersion = Progression.version();
        if (!variants.isOpen() && craftable.refresh() && filtering())
            stale = true;
        if (stale)
            refilter();
        if (opening || unlocksChanged)
            swellTabs();
        opening = false;
    }

    // As in vanilla, the category of something new swells when the book opens and when it was unlocked.
    private void swellTabs()
    {
        catalog.producible().stream()
                .filter(Progression::isHighlighted)
                .filter(item -> !filtering() || canMake(item))
                .map(catalog::tabOf)
                .forEach(rail::swell);
    }

    private boolean canMake(BookIngredient item)
    {
        return item.item().map(craftable::contains).orElse(false);
    }

    private void syncTabs()
    {
        if (catalog.bookmarked().isEmpty() && state.tab == BrowseTab.BOOKMARKS)
            state.tab = BrowseTab.ALL;
        tabs = BrowseTab.visible(!catalog.bookmarked().isEmpty());
        rail.setTabs(tabs, tabs.indexOf(state.tab));
    }

    private void searchChanged(String text)
    {
        JeiSearch.setQuery(text);
        refilter();
    }

    private void refilter()
    {
        BrowseQuery query = new BrowseQuery(state.tab, search.getValue(), filtering());
        state.entries = query.entries(catalog, this::canMake);
        state.pager.fill(state.entries.size(), query);
        state.hint = state.entries.isEmpty() && JeiSession.running() ? emptyHint() : null;
        variants.close();
    }

    private Component emptyHint()
    {
        if (VanillaRecipes.all().isEmpty())
            return NO_RECIPES;
        return catalog.producible().stream().noneMatch(catalog::unlocked) ? NOTHING_UNLOCKED : null;
    }

    boolean filtering()
    {
        return craftable.bound() && session.isFiltering();
    }

    private void toggleFilter()
    {
        session.toggleFiltering();
        if (filtering())
            craftable.reload();
        refilter();
    }

    void leave()
    {
        variants.close();
        search.setFocused(false);
    }

    boolean variantsOpen()
    {
        return variants.isOpen();
    }

    void closeVariants()
    {
        variants.close();
    }

    @Override
    public BookRail rail()
    {
        return rail;
    }

    @Override
    public void selectTab(int index, int button)
    {
        state.tab = tabs.get(index);
        rail.showTab(index);
        refilter();
    }

    @Override
    public int page()
    {
        return state.pager.page();
    }

    @Override
    public int pages()
    {
        return state.pager.pageCount();
    }

    @Override
    public void step(int delta)
    {
        state.pager.step(delta);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
    {
        rail.render(graphics, mouseX, mouseY, partialTick);
        Canvas.widget(search, graphics, mouseX, mouseY, partialTick);
        tooltip = PendingTooltip.NONE;

        Rect filter = geometry.filter();
        if (craftable.bound())
        {
            boolean over = filter.contains(mouseX, mouseY);
            boolean on = session.isFiltering();
            Canvas.sprite(graphics, filterSprites.get(on, over), filter.x(), filter.y(), filter.width(), filter.height());
            if (over)
                tooltip = PendingTooltip.of(on ? craftableTooltip : TOOLTIP_ALL);
        }

        if (state.hint != null)
            renderHint(graphics);

        GridPager pager = state.pager;
        for (int i = 0; i < pager.shown(); i++)
            renderCell(graphics, state.entries.get(pager.first() + i),
                    geometry.gridX() + GridPager.cellX(i), geometry.gridY() + GridPager.cellY(i));

        int hovered = pager.cellAt(mouseX - geometry.gridX(), mouseY - geometry.gridY());
        if (hovered >= 0)
        {
            List<BookIngredient> entry = state.entries.get(pager.first() + hovered);
            tooltip = itemTooltip(shown(entry), unlocksMore(entry), entry.size() > 1);
        }
    }

    private void renderHint(GuiGraphics graphics)
    {
        Font font = Minecraft.getInstance().font;
        Rect body = geometry.body();
        List<FormattedCharSequence> lines = font.split(state.hint, body.width() - 2 * HINT_MARGIN);
        int y = body.y() + (body.height() - lines.size() * font.lineHeight) / 2;
        for (FormattedCharSequence line : lines)
        {
            graphics.drawString(font, line, body.x() + (body.width() - font.width(line)) / 2, y, HINT_COLOR, true);
            y += font.lineHeight;
        }
    }

    // Drawn last, over the pager too, and the only thing hovered while it is open, as in vanilla.
    void renderVariants(GuiGraphics graphics, int mouseX, int mouseY)
    {
        if (!variants.isOpen())
            return;
        variants.render(graphics, (variant, slotX, slotY) -> renderCell(graphics, List.of(variant), slotX, slotY));
        BookIngredient hovered = variants.variantAt(mouseX, mouseY);
        tooltip = hovered == null ? PendingTooltip.NONE : itemTooltip(hovered, Progression.unlocksMore(hovered), false);
    }

    private static PendingTooltip itemTooltip(BookIngredient item, boolean unlocksMore, boolean variants)
    {
        PendingTooltip tooltip = PendingTooltip.lines(() ->
        {
            TooltipFlag flag = Minecraft.getInstance().options.advancedItemTooltips
                    ? TooltipFlag.ADVANCED
                    : TooltipFlag.NORMAL;
            List<Component> lines = new ArrayList<>(BookTooltips.whileBuilding(() -> item.tooltip(flag)));
            if (unlocksMore)
                lines.add(TOOLTIP_UNLOCKS_MORE);
            if (variants)
                lines.add(TOOLTIP_VARIANTS);
            return lines;
        });
        Component title = Component.translatable("narration.recipe", item.displayName());
        return variants
                ? tooltip.narrated(title, PendingTooltip.CLICK, NARRATED_VARIANTS)
                : tooltip.narrated(title, PendingTooltip.CLICK);
    }

    @Override
    public PendingTooltip tooltip()
    {
        return tooltip;
    }

    // Which variant an entry shows right now: they take turns, as in vanilla's book.
    private BookIngredient shown(List<BookIngredient> entry)
    {
        return entry.get(state.ticks / VARIANT_TICKS % entry.size());
    }

    // Every variant's highlight is claimed, so one swell stands for the lot.
    private void renderCell(GuiGraphics graphics, List<BookIngredient> entry, int cellX, int cellY)
    {
        UnlockKey key = entry.get(0).unlockKey();
        boolean fresh = false;
        for (BookIngredient variant : entry)
            fresh |= Progression.takeHighlight(variant);
        if (fresh)
            state.highlights.start(key);

        boolean swelling = state.highlights.active(key);
        float scale = state.highlights.scale(key);
        if (swelling)
            Canvas.scaleAbout(graphics, cellX + ITEM_INSET + 8, cellY + ITEM_INSET + 8, scale, scale);
        try
        {
            Canvas.sprite(graphics, slotFor(entry), cellX, cellY, GridPager.CELL, GridPager.CELL);
            shown(entry).render(graphics, cellX + ITEM_INSET, cellY + ITEM_INSET);
        }
        finally
        {
            if (swelling)
                Canvas.pop(graphics);
        }
    }

    // With nothing to check against, no entry is marked as one the player cannot make.
    ResourceLocation slotFor(List<BookIngredient> entry)
    {
        boolean canMake = !craftable.bound()
                || entry.stream().anyMatch(this::canMake);
        return SlotSprites.of(entry.size() > 1, unlocksMore(entry), canMake);
    }

    private static boolean unlocksMore(List<BookIngredient> entry)
    {
        return entry.stream().anyMatch(Progression::unlocksMore);
    }

    // Like vanilla's overlay, an open variants panel takes the click wherever it lands and closes.
    boolean clickVariants(double mouseX, double mouseY, int button)
    {
        if (!variants.isOpen())
            return false;
        BookIngredient variant = variants.variantAt(mouseX, mouseY);
        variants.close();
        if (variant != null)
            open.accept(variant, button);
        return true;
    }

    @Override
    public boolean click(double mouseX, double mouseY, int button, boolean doubleClick)
    {
        boolean onSearch = geometry.search().contains(mouseX, mouseY);
        search.setFocused(onSearch);
        if (onSearch)
        {
            // Right-click clears, as in the creative inventory.
            if (button == 1)
                search.setValue("");
            else
                Input.click(search, mouseX, mouseY, button, doubleClick);
            return true;
        }

        if (craftable.bound() && geometry.filter().contains(mouseX, mouseY))
        {
            BookSounds.click();
            toggleFilter();
            return true;
        }

        int index = state.pager.cellAt(mouseX - geometry.gridX(), mouseY - geometry.gridY());
        if (index < 0)
            return false;
        List<BookIngredient> entry = state.entries.get(state.pager.first() + index);
        if (entry.size() > 1)
        {
            BookSounds.click();
            variants.open(entry, geometry.gridX() + GridPager.cellX(index), geometry.gridY() + GridPager.cellY(index),
                    geometry.x() + BookGeometry.WIDTH / 2, geometry.y() + 13 + geometry.height() / 2);
        }
        else
            open.accept(entry.get(0), button);
        return true;
    }
}
