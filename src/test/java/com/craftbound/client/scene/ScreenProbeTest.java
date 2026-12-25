package com.craftbound.client.scene;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class ScreenProbeTest
{
    @Test
    void aTooltipIsKnownByAnyPartOfItsText()
    {
        ScreenProbe probe = new ScreenProbe(List.of("screen none", "tooltip Not unlocked yet"), List.of());

        assertTrue(probe.shows(List.of("tooltip")));
        assertTrue(probe.shows(List.of("tooltip", "unlocked yet")));
        assertFalse(probe.shows(List.of("tooltip", "missing")));
        assertFalse(probe.shows(List.of("toast", "unlocked yet")));
    }

    @Test
    void theRestOfTheStateIsKnownByWholeLines()
    {
        ScreenProbe probe = new ScreenProbe(List.of("page 1/12"), List.of());

        assertTrue(probe.shows(List.of("page", "1/12")));
        assertFalse(probe.shows(List.of("page", "1/1")));
        assertFalse(probe.shows(List.of("tooltip")));
    }
}
