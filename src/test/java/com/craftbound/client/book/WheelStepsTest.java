package com.craftbound.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class WheelStepsTest
{
    private final WheelSteps wheel = new WheelSteps();

    @Test
    void aNotchDownGoesForwardAndANotchUpBack()
    {
        assertEquals(1, wheel.turn(-1));
        assertEquals(-1, wheel.turn(1));
    }

    @Test
    void partsOfANotchAddUpToOneStep()
    {
        assertEquals(0, wheel.turn(-0.25));
        assertEquals(0, wheel.turn(-0.5));
        assertEquals(1, wheel.turn(-0.25));
        assertEquals(0, wheel.turn(-0.75));
    }

    @Test
    void turningBackForgetsTheStartedNotch()
    {
        assertEquals(0, wheel.turn(-0.75));
        assertEquals(0, wheel.turn(0.75));
        assertEquals(-1, wheel.turn(0.25));
    }

    @Test
    void aFastTurnIsStillOneStep()
    {
        assertEquals(1, wheel.turn(-5));
        assertEquals(0, wheel.turn(-0.5));
    }

    @Test
    void aSidewaysTurnIsNoStep()
    {
        assertEquals(0, wheel.turn(0));
    }
}
