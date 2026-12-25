package com.craftbound.client.book.search;

import java.util.List;
import java.util.regex.Pattern;

public final class SearchSyntax
{
    // JEI's search prefixes: mod, tag, tooltip, creative tab, colour, resource id, and exclusion.
    private static final String OPERATORS = "@#$%^&-";
    // A word, or several held together by quotes.
    private static final Pattern WORD = Pattern.compile("-?\".*?(?:\"|$)|\\S+");

    private SearchSyntax()
    {
    }

    // Splits as JEI does: a name has to contain every word, in any order.
    public static List<String> words(String text)
    {
        return WORD.matcher(text).results()
                .map(match -> match.group().replace("\"", ""))
                .filter(word -> !word.isEmpty())
                .toList();
    }

    // Whether the text only names items, with none of JEI's operators filtering by something else.
    public static boolean isPlainName(String text)
    {
        return !text.contains("|") && words(text).stream().noneMatch(word -> OPERATORS.indexOf(word.charAt(0)) >= 0);
    }
}
