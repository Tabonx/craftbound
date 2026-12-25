package com.craftbound.client.scene;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

import com.craftbound.client.book.Rect;

// Something on screen a scene can name, and what it shows.
public record Element(String name, Rect area, String label, Owner owner)
{
    public enum Owner
    {
        // The book's page, which everything else of the book lies on.
        PAGE,
        BOOK,
        // The open screen's frame, which its slots and sometimes the book's toggle lie on.
        FRAME,
        SCREEN
    }

    public static Element ofBook(String name, Rect area, String label)
    {
        return new Element(name, area, label, Owner.BOOK);
    }

    public static Element ofScreen(String name, Rect area, String label)
    {
        return new Element(name, area, label, Owner.SCREEN);
    }

    // Whether a scene means this one by `name`: exactly it, any of several alike, or with a * at the
    // end anything that starts so.
    boolean goesBy(String asked)
    {
        return asked.endsWith("*")
                ? name.startsWith(asked.substring(0, asked.length() - 1))
                : name.equals(asked) || name.startsWith(asked + "#");
    }

    // Whole words only, or everything uncraftable would be craftable too.
    boolean says(String words)
    {
        return Pattern.compile("(?<!\\w)" + Pattern.quote(words) + "(?!\\w)").matcher(label).find();
    }

    // The second of several with one name is called name#2.
    static List<Element> numbered(List<Element> elements)
    {
        Map<String, Integer> seen = new HashMap<>();
        return elements.stream().map(element ->
        {
            int number = seen.merge(element.name, 1, Integer::sum);
            return number == 1 ? element
                    : new Element(element.name + "#" + number, element.area, element.label, element.owner);
        }).toList();
    }

    // The way every name is spelled: "Mechanical Mixing" is mechanical-mixing.
    public static String slug(String text)
    {
        return text.strip().toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", "-");
    }

    @Override
    public String toString()
    {
        return "%s  [%d,%d %dx%d]  %s".formatted(name, area.x(), area.y(), area.width(), area.height(), label).strip();
    }
}
