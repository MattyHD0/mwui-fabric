package dev.mwtty.mwui.core;

import net.minecraft.client.Minecraft;

public final class Screens {
    private Screens() {}

    /**
     * Closes the current screen at the end of the tick. Closing it inside the Esc key event lets the same
     * key press reach the game and open the pause menu, so screens handle Esc with this and swallow the event.
     */
    public static void closeLater() {
        Deferred.later(() -> Minecraft.getInstance().setScreenAndShow(null));
    }
}
