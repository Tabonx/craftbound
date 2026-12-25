package com.craftbound.client.jei;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

class RecipeGroupTest
{
    private static final Component TITLE = Component.literal("Crafting");

    @Test
    void aCategoryWithoutStationsShowsOnlyItsName()
    {
        assertEquals(List.of(TITLE), RecipeGroup.tooltip(TITLE, List.of()));
    }

    @Test
    void everyStationIsNamedWhileTheyAreFew()
    {
        assertEquals(List.of("Crafting", "a", "b", "c", "d", "e"),
                RecipeGroup.tooltip(TITLE, List.of("a", "b", "c", "d", "e")).stream()
                        .map(Component::getString)
                        .toList());
    }

    @Test
    void theRestOfTooManyStationsIsCounted()
    {
        List<Component> lines = RecipeGroup.tooltip(TITLE, List.of("a", "b", "c", "d", "e", "f", "g"));
        assertEquals(7, lines.size());
        assertEquals("e", lines.get(5).getString());
        assertEquals(2, ((TranslatableContents) lines.get(6).getContents()).getArgs()[0]);
    }
}
