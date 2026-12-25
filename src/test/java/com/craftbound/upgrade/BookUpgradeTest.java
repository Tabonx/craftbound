package com.craftbound.upgrade;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BookUpgradeTest
{
    @Test
    void hintsStayHiddenUntilTheLensIsBound()
    {
        assertFalse(BookUpgrade.hintsUnlocked(true, true, false));
        assertTrue(BookUpgrade.hintsUnlocked(true, true, true));
    }

    @Test
    void hintsShowOnAServerWithoutCraftbound()
    {
        assertTrue(BookUpgrade.hintsUnlocked(true, false, false));
    }

    @Test
    void hintsShowWhenThePackTurnsTheGateOff()
    {
        assertTrue(BookUpgrade.hintsUnlocked(false, true, false));
    }

    @Test
    void bindingAnnouncesItself()
    {
        assertTrue(BookUpgrade.announces(true, false, true));
    }

    @Test
    void aBookBoundBeforeJoiningStaysQuiet()
    {
        assertFalse(BookUpgrade.announces(false, false, true));
    }

    @Test
    void resendingOrUnbindingStaysQuiet()
    {
        assertFalse(BookUpgrade.announces(true, true, true));
        assertFalse(BookUpgrade.announces(true, true, false));
    }
}
