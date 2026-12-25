package com.craftbound.client.placement;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;

import com.craftbound.placement.PlacementAccess;

import org.junit.jupiter.api.Test;

class PlaceRefusalTest
{
    @Test
    void whatTheVanillaBookHoldsIsPlacedByAnyServer()
    {
        assertEquals(Optional.empty(), PlaceRefusal.of(true, PlacementAccess.PLACE, true, true));
        assertEquals(Optional.empty(), PlaceRefusal.of(true, PlacementAccess.PLACE, false, true));
    }

    @Test
    void onlyAServerWithCraftboundLendsARecipe()
    {
        assertEquals(Optional.empty(),
                PlaceRefusal.of(true, PlacementAccess.PLACE_WITH_TEMPORARY_GRANT, true, true));
        assertEquals(Optional.of(PlaceRefusal.SERVER),
                PlaceRefusal.of(true, PlacementAccess.PLACE_WITH_TEMPORARY_GRANT, false, true));
    }

    @Test
    void limitedCraftingIsTheReasonOnAnyServer()
    {
        for (boolean craftboundOnServer : new boolean[] {true, false})
            assertEquals(Optional.of(PlaceRefusal.LIMITED),
                    PlaceRefusal.of(true, PlacementAccess.REFUSE, craftboundOnServer, true));
    }

    @Test
    void missingItemsAreTheReasonOnlyWhenNothingElseStandsInTheWay()
    {
        assertEquals(Optional.of(PlaceRefusal.MISSING_ITEMS),
                PlaceRefusal.of(true, PlacementAccess.PLACE, true, false));
        assertEquals(Optional.of(PlaceRefusal.MISSING_ITEMS),
                PlaceRefusal.of(true, PlacementAccess.PLACE_WITH_TEMPORARY_GRANT, true, false));
        assertEquals(Optional.of(PlaceRefusal.LIMITED),
                PlaceRefusal.of(true, PlacementAccess.REFUSE, true, false));
        assertEquals(Optional.of(PlaceRefusal.SERVER),
                PlaceRefusal.of(true, PlacementAccess.PLACE_WITH_TEMPORARY_GRANT, false, false));
    }

    @Test
    void aRecipeTooLargeIsNeverExplainedByWhatThePlayerCouldFix()
    {
        for (PlacementAccess access : PlacementAccess.values())
            for (boolean hasItems : new boolean[] {true, false})
                assertEquals(Optional.of(PlaceRefusal.TOO_LARGE), PlaceRefusal.of(false, access, false, hasItems));
    }
}
