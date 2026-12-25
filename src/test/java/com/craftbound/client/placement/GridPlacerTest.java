package com.craftbound.client.placement;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;

import com.craftbound.placement.PlacementAccess;

import org.junit.jupiter.api.Test;

class GridPlacerTest
{
    @Test
    void whatTheVanillaBookHoldsIsPlacedByAnyServer()
    {
        assertEquals(Optional.empty(), GridPlacer.refusal(PlacementAccess.PLACE, true));
        assertEquals(Optional.empty(), GridPlacer.refusal(PlacementAccess.PLACE, false));
    }

    @Test
    void onlyAServerWithCraftboundLendsARecipe()
    {
        assertEquals(Optional.empty(), GridPlacer.refusal(PlacementAccess.PLACE_WITH_TEMPORARY_GRANT, true));
        assertEquals(Optional.of("craftbound.recipebook.place.server"),
                GridPlacer.refusal(PlacementAccess.PLACE_WITH_TEMPORARY_GRANT, false));
    }

    @Test
    void limitedCraftingIsTheReasonOnAnyServer()
    {
        for (boolean craftboundOnServer : new boolean[] {true, false})
            assertEquals(Optional.of("craftbound.recipebook.place.limited"),
                    GridPlacer.refusal(PlacementAccess.REFUSE, craftboundOnServer));
    }
}
