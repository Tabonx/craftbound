package com.craftbound.client.jei;

import java.util.List;
import java.util.stream.Stream;

import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.vanilla.IJeiIngredientInfoRecipe;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

// JEI's page of text about an item, laid out for the room the book has. JEI's own has one size, which
// the book would have to shrink, letters and all.
public final class InformationPage extends AbstractRecipeCategory<IJeiIngredientInfoRecipe>
{
    // In the book's header, where other recipes have their place button, so the text has the whole page.
    private static final int SLOT_Y = -18;
    private static final int SLOT_SIZE = 16;
    // Level with the back arrow on the left and with the header's buttons on the right.
    private static final int LEFT = 1;
    private static final int RIGHT = 3;
    private static final int TOP = 3;
    private static final int TEXT_COLOR = 0xFF404040;

    private final IFocusGroup focuses;
    // The text where all of it fits. Every page shown is a category of its own.
    private Text fitting = null;

    private InformationPage(IRecipeCategory<?> information, IFocusGroup focuses, int width, int height)
    {
        super(RecipeTypes.INFORMATION, information.getTitle(), information.getIcon(), width, height);
        this.focuses = focuses;
    }

    @SuppressWarnings("unchecked")
    static <T> IRecipeCategory<T> replacing(IRecipeCategory<T> category, IFocusGroup focuses)
    {
        return category.getRecipeType().equals(RecipeTypes.INFORMATION)
                ? (IRecipeCategory<T>) new InformationPage(category, focuses, category.getWidth(), category.getHeight())
                : category;
    }

    // Any other recipe stays as it is.
    public static IRecipeLayoutDrawable<?> fit(IRecipeLayoutDrawable<?> shown, int width, int height)
    {
        if (!(shown.getRecipeCategory() instanceof InformationPage page)
                || page.getWidth() == width && page.getHeight() == height)
            return shown;
        return JeiSession.runtime().<IRecipeLayoutDrawable<?>>map(runtime -> BookRecipes.bareLayout(
                runtime.getRecipeManager(), new InformationPage(page, page.focuses, width, height),
                (IJeiIngredientInfoRecipe) shown.getRecipe(), page.focuses)).orElse(shown);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, IJeiIngredientInfoRecipe recipe, IFocusGroup focuses)
    {
        builder.addInputSlot(getWidth() - RIGHT - SLOT_SIZE - 1, SLOT_Y).setStandardSlotBackground()
                .addTypedIngredients(recipe.getIngredients());
        builder.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).addTypedIngredients(recipe.getIngredients());
    }

    // Only a text too long for the page gets a scroll box, which would keep the wheel from turning the page.
    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, IJeiIngredientInfoRecipe recipe, IFocusGroup focuses)
    {
        int width = getWidth() - LEFT - RIGHT;
        int height = getHeight() - TOP;
        Text text = Text.wrapped(recipe.getDescription(), width);
        fitting = text.getHeight() <= height ? text : null;
        if (fitting != null)
            return;
        int wholeLines = height - height % Minecraft.getInstance().font.lineHeight;
        var box = builder.addScrollBoxWidget(width, wholeLines, LEFT, TOP);
        box.setContents(Text.wrapped(recipe.getDescription(), box.getContentAreaWidth()));
    }

    @Override
    public void draw(IJeiIngredientInfoRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX,
            double mouseY)
    {
        if (fitting != null)
            fitting.draw(graphics, LEFT, TOP);
    }

    private record Text(Font font, List<FormattedCharSequence> lines, int getWidth) implements IDrawable
    {
        static Text wrapped(List<FormattedText> text, int width)
        {
            Font font = Minecraft.getInstance().font;
            return new Text(font, text.stream().flatMap(line -> wrap(font, line, width)).toList(), width);
        }

        private static Stream<FormattedCharSequence> wrap(Font font, FormattedText line, int width)
        {
            List<FormattedCharSequence> lines = font.split(line, width);
            return lines.isEmpty() ? Stream.of(FormattedCharSequence.EMPTY) : lines.stream();
        }

        @Override
        public int getHeight()
        {
            return lines.size() * font.lineHeight;
        }

        @Override
        public void draw(GuiGraphics graphics, int x, int y)
        {
            for (int i = 0; i < lines.size(); i++)
                graphics.drawString(font, lines.get(i), x, y + i * font.lineHeight, TEXT_COLOR, false);
        }
    }
}
