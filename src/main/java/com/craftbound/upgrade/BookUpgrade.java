package com.craftbound.upgrade;

// While a Bookbinder's Lens is bound into the book, the book marks the items that would unlock
// more recipes.
public final class BookUpgrade
{
    // The lens cannot exist on a server without Craftbound, so the marks must show there
    // regardless: gating them on an unobtainable item would hide them forever.
    public static boolean hintsUnlocked(boolean gated, boolean craftboundOnServer, boolean bound)
    {
        return !gated || !craftboundOnServer || bound;
    }

    // The client announces a bind when the server's answer turns from unbound to bound. The first
    // answer after joining is only where the client starts from, so a book bound long ago stays quiet.
    public static boolean announces(boolean synced, boolean wasBound, boolean bound)
    {
        return synced && !wasBound && bound;
    }

    private BookUpgrade() {}
}
