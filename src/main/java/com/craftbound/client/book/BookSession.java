package com.craftbound.client.book;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundRecipeBookChangeSettingsPacket;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.inventory.RecipeBookType;

// Whether the book is open on a kind of station, and whether it lists only what can be made there. Both
// are vanilla's own recipe book settings, which any server saves with the player. A screen without a
// recipe book of its own shares the crafting one's.
public record BookSession(RecipeBookType station)
{
    public static BookSession of(AbstractContainerMenu menu)
    {
        return new BookSession(menu instanceof RecipeBookMenu recipeBook
                ? recipeBook.getRecipeBookType()
                : RecipeBookType.CRAFTING);
    }

    public boolean isOpen()
    {
        return player().getRecipeBook().isOpen(station);
    }

    public void toggleOpen()
    {
        player().getRecipeBook().setOpen(station, !isOpen());
        save();
    }

    public boolean isFiltering()
    {
        return player().getRecipeBook().isFiltering(station);
    }

    public void toggleFiltering()
    {
        player().getRecipeBook().setFiltering(station, !isFiltering());
        save();
    }

    private void save()
    {
        player().connection.send(new ServerboundRecipeBookChangeSettingsPacket(station, isOpen(), isFiltering()));
    }

    private static LocalPlayer player()
    {
        return Minecraft.getInstance().player;
    }
}
