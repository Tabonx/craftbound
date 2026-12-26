package com.craftbound.client.integration;

import java.util.Set;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import com.craftbound.client.placement.RecipePlacer;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;

// A screen with no grid of its own, like a storage terminal, leaves craftable null.
// filterName is what the book says while it lists only the craftable items. A furnace has its buttons
// show a furnace, as vanilla's does.
public record MenuBinding(RecipePlacer placer, Supplier<Set<Item>> craftable, IntSupplier version,
        Component filterName, boolean furnace)
{
    public static final Component CRAFTABLE = Component.translatable("gui.recipebook.toggleRecipes.craftable");

    public MenuBinding(RecipePlacer placer, Supplier<Set<Item>> craftable, IntSupplier version)
    {
        this(placer, craftable, version, CRAFTABLE, false);
    }

    public static MenuBinding placing(RecipePlacer placer)
    {
        return new MenuBinding(placer, null, () -> 0);
    }
}
