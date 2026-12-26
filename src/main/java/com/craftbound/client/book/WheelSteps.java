package com.craftbound.client.book;

// Whole notches of a wheel that may turn by parts of one, as a touchpad does. Counted the way vanilla
// counts them for the hotbar: turning back starts over, and one turn never makes more than one step.
final class WheelSteps
{
    private double turned = 0;

    // +1 down, -1 up, 0 until a notch is full.
    int turn(double scrollY)
    {
        if (scrollY * turned < 0)
            turned = 0;
        turned += scrollY;
        int notches = (int) turned;
        turned -= notches;
        return -Integer.signum(notches);
    }
}
