package com.craftbound.client.placement;

import java.util.Optional;

import com.craftbound.placement.PlacementAccess;

// Why the open menu would not take a recipe of its own kind, most lasting reason first: more items do
// not help a recipe that is too large.
enum PlaceRefusal
{
    TOO_LARGE("jei.tooltip.error.recipe.transfer.too.large.player.inventory"),
    LIMITED("craftbound.recipebook.place.limited"),
    SERVER("craftbound.recipebook.place.server"),
    MISSING_ITEMS("jei.tooltip.error.recipe.transfer.missing");

    final String key;

    PlaceRefusal(String key)
    {
        this.key = key;
    }

    // The server answers nothing itself when it leaves the grid empty. Only Craftbound's lends a recipe.
    static Optional<PlaceRefusal> of(boolean fits, PlacementAccess access, boolean craftboundOnServer,
            boolean hasItems)
    {
        if (!fits)
            return Optional.of(TOO_LARGE);
        if (access == PlacementAccess.REFUSE)
            return Optional.of(LIMITED);
        if (access == PlacementAccess.PLACE_WITH_TEMPORARY_GRANT && !craftboundOnServer)
            return Optional.of(SERVER);
        return hasItems ? Optional.empty() : Optional.of(MISSING_ITEMS);
    }
}
