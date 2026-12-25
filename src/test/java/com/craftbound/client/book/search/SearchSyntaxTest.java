package com.craftbound.client.book.search;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class SearchSyntaxTest
{
    @Test
    void wordsAreAName()
    {
        assertTrue(SearchSyntax.isPlainName("oak planks"));
        assertTrue(SearchSyntax.isPlainName("  brass "));
        assertTrue(SearchSyntax.isPlainName("tnt-minecart"));
    }

    @Test
    void anOperatorAnywhereMakesItAFilter()
    {
        assertFalse(SearchSyntax.isPlainName("@create"));
        assertFalse(SearchSyntax.isPlainName("sheet @create"));
        assertFalse(SearchSyntax.isPlainName("#logs"));
        assertFalse(SearchSyntax.isPlainName("$fuel"));
        assertFalse(SearchSyntax.isPlainName("planks -oak"));
        assertFalse(SearchSyntax.isPlainName("iron|gold"));
    }

    @Test
    void quotesAroundAnOperatorDoNotHideIt()
    {
        assertFalse(SearchSyntax.isPlainName("\"@create\""));
    }

    @Test
    void wordsAreSplitAtAnyWhitespace()
    {
        assertEquals(List.of("planks", "oak"), SearchSyntax.words("  planks \t oak "));
        assertEquals(List.of(), SearchSyntax.words(" "));
    }

    @Test
    void quotesHoldWordsTogetherEvenBeforeTheyAreClosed()
    {
        assertEquals(List.of("oak planks", "slab"), SearchSyntax.words("\"oak planks\" slab"));
        assertEquals(List.of("oak pl"), SearchSyntax.words("\"oak pl"));
        assertEquals(List.of(), SearchSyntax.words("\""));
    }
}
