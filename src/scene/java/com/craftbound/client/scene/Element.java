package com.craftbound.client.scene;

import java.util.Locale;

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
