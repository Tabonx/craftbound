package com.craftbound.client.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.craftbound.client.book.Rect;

class ElementTest
{
    @Test
    void uncraftableIsNotCraftable()
    {
        assertTrue(element("entry:a", "Oak Planks, craftable").says("craftable"));
        assertFalse(element("entry:a", "Oak Planks, uncraftable").says("craftable"));
    }

    @Test
    void severalWithOneNameAreNumbered()
    {
        List<String> names = Element.numbered(List.of(element("a", ""), element("b", ""), element("a", ""),
                element("a", ""))).stream().map(Element::name).toList();

        assertEquals(List.of("a", "b", "a#2", "a#3"), names);
    }

    @Test
    void aNameStandsForAllThatShareItAndANumberForOne()
    {
        assertTrue(element("entry:potion#2", "").goesBy("entry:potion"));
        assertTrue(element("entry:potion#2", "").goesBy("entry:potion#2"));
        assertFalse(element("entry:potion", "").goesBy("entry:potion#2"));
        assertFalse(element("entry:potion_of", "").goesBy("entry:potion"));
    }

    @Test
    void aStarStandsForAnyEnding()
    {
        assertTrue(element("entry:potion", "").goesBy("entry:*"));
        assertFalse(element("tab:all", "").goesBy("entry:*"));
    }

    private static Element element(String name, String label)
    {
        return Element.ofScreen(name, new Rect(0, 0, 1, 1), label);
    }
}
