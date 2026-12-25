package com.craftbound.client.placement;

import java.util.Optional;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundPlaceRecipePacket;
import net.minecraft.world.item.crafting.RecipeHolder;

// Vanilla's own request to place a recipe, which its server takes only for what the player's vanilla
// recipe book holds. The server keeps the client's copy of that book in step with its own.
final class VanillaPlacement
{
    static boolean knows(LocalPlayer player, RecipeHolder<?> recipe)
    {
        return of(player, player.containerMenu.containerId, recipe, false).isPresent();
    }

    static Optional<Packet<?>> of(LocalPlayer player, int containerId, RecipeHolder<?> recipe, boolean placeAll)
    {
        //? if >=1.21.4 {
        /*var displays = recipe.value().display();
        return player.getRecipeBook().getCollections().stream()
                .flatMap(collection -> collection.getRecipes().stream())
                .filter(entry -> displays.contains(entry.display()))
                .findFirst()
                .map(entry -> new ServerboundPlaceRecipePacket(containerId, entry.id(), placeAll));
        *///?} else {
        return player.getRecipeBook().contains(recipe)
                ? Optional.of(new ServerboundPlaceRecipePacket(containerId, recipe, placeAll))
                : Optional.empty();
        //?}
    }

    private VanillaPlacement() {}
}
