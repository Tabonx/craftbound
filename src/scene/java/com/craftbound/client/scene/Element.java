package com.craftbound.client.scene;

import com.craftbound.client.book.Rect;

// Something on screen a scene can name, and what it shows.
public record Element(String name, Rect area, String label)
{
    // The way every name is spelled: "Mechanical Mixing" is mechanical-mixing.
    public static String slug(String text)
    {
        return text.strip().toLowerCase(java.util.Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", "-");
    }

    @Override
    public String toString()
    {
        return "%s  [%d,%d %dx%d]  %s".formatted(name, area.x(), area.y(), area.width(), area.height(), label).strip();
    }
}
