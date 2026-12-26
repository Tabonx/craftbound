package com.craftbound.client.jei;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import com.craftbound.client.book.BookRail;

import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.recipe.category.IRecipeCategory;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

// One recipe category and its recipes involving the focused ingredient, shown as a rail tab.
public final class RecipeGroup implements BookRail.Tab
{
    private static final int NAMED_STATIONS = 5;

    private final IRecipeCategory<?> category;
    private final Component title;
    private final List<String> stations;
    private final List<IRecipeLayoutDrawable<?>> recipes;
    private final List<Supplier<IRecipeLayoutDrawable<?>>> made;
    private final Icon icon;

    public RecipeGroup(IRecipeCategory<?> category, Component title, List<String> stations,
            List<IRecipeLayoutDrawable<?>> recipes, List<Supplier<IRecipeLayoutDrawable<?>>> made, Icon icon)
    {
        this.category = category;
        this.title = title;
        this.stations = stations;
        this.recipes = recipes;
        this.made = made;
        this.icon = icon;
    }

    public IRecipeCategory<?> category()
    {
        return category;
    }

    @Override
    public Component title()
    {
        return title;
    }

    @Override
    public List<Component> tooltip()
    {
        return tooltip(title, stations);
    }

    // The blocks the recipes are made in, cut short as vanilla cuts a server's list of players.
    static List<Component> tooltip(Component title, List<String> stations)
    {
        List<Component> lines = new ArrayList<>(List.of(title));
        stations.stream()
                .limit(NAMED_STATIONS)
                .forEach(station -> lines.add(Component.literal(station).withStyle(ChatFormatting.GRAY)));
        if (stations.size() > NAMED_STATIONS)
            lines.add(Component.translatable("multiplayer.status.and_more", stations.size() - NAMED_STATIONS)
                    .withStyle(ChatFormatting.GRAY));
        return lines;
    }

    public List<IRecipeLayoutDrawable<?>> recipes()
    {
        return recipes;
    }

    // What else is made in the focused ingredient. That may be a whole category, so each recipe is laid
    // out only once shown.
    public List<Supplier<IRecipeLayoutDrawable<?>>> made()
    {
        return made;
    }

    boolean isEmpty()
    {
        return recipes.isEmpty() && made.isEmpty();
    }

    IRecipeLayoutDrawable<?> first()
    {
        return recipes.isEmpty() ? made.get(0).get() : recipes.get(0);
    }

    @Override
    public void drawIcon(GuiGraphics graphics, int x, int y)
    {
        icon.draw(graphics, x, y);
    }

    @FunctionalInterface
    public interface Icon
    {
        void draw(GuiGraphics graphics, int x, int y);
    }
}
