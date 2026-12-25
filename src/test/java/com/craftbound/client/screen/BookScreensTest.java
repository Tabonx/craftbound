package com.craftbound.client.screen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.resources.ResourceLocation;

class BookScreensTest
{
    private static final ResourceLocation ICON = ResourceLocation.withDefaultNamespace("recipe_book/button");

    // Farmer's Delight's cooking pot.
    @Test
    void aRecipeButtonIsKnownByItsIconWhateverItHighlightsWith()
    {
        assertTrue(BookScreens.isRecipeButton(new WidgetSprites(ICON,
                ResourceLocation.withDefaultNamespace("recipe_book/button_highlighted"))));
        assertTrue(BookScreens.isRecipeButton(new WidgetSprites(ICON,
                ResourceLocation.fromNamespaceAndPath("farmersdelight", "recipe_book/cooking_pot_highlighted"))));
    }

    @Test
    void anotherButtonIsNotOne()
    {
        assertFalse(BookScreens.isRecipeButton(new WidgetSprites(
                ResourceLocation.withDefaultNamespace("recipe_book/page_forward"), ICON)));
        assertFalse(BookScreens.isRecipeButton(null));
    }
}
