package com.craftbound.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import net.minecraft.SharedConstants;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.crafting.Recipe;

class RecipeTabsTest
{
    //? if >=1.21.4 {
    /*private static final String STICK = "\"minecraft:stick\"";
    *///?} else {
    private static final String STICK = "{\"item\": \"minecraft:stick\"}";
    //?}

    @BeforeAll
    static void bootstrap()
    {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void craftingRecipesLandOnTheirOwnRibbon()
    {
        assertEquals(BrowseTab.BUILDING, tabOf("crafting_shapeless", "building"));
        assertEquals(BrowseTab.REDSTONE, tabOf("crafting_shapeless", "redstone"));
        assertEquals(BrowseTab.EQUIPMENT, tabOf("crafting_shapeless", "equipment"));
        assertEquals(BrowseTab.MISC, tabOf("crafting_shapeless", "misc"));
    }

    @Test
    void everyCookingStationFoldsItsBlocksOntoBuilding()
    {
        for (String station : new String[] {"smelting", "blasting", "smoking", "campfire_cooking"})
        {
            assertEquals(BrowseTab.BUILDING, tabOf(station, "blocks"));
            assertEquals(BrowseTab.MISC, tabOf(station, "food"));
            assertEquals(BrowseTab.MISC, tabOf(station, "misc"));
        }
    }

    @Test
    void stationsWithoutACategoryLandNowhere()
    {
        assertNull(tabOf("stonecutting", "building"));
    }

    private static BrowseTab tabOf(String type, String category)
    {
        String json = """
                {"type": "minecraft:%s", "category": "%s", "ingredient": %s, "ingredients": [%s],
                 "result": {"id": "minecraft:lever", "count": 1}}""".formatted(type, category, STICK, STICK);
        var ops = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY)
                .createSerializationContext(JsonOps.INSTANCE);
        return RecipeTabs.tabOf(Recipe.CODEC.parse(ops, JsonParser.parseString(json)).getOrThrow());
    }
}
