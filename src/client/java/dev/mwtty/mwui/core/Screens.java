package dev.mwtty.mwui.core;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public final class Screens {
    private Screens() {}

    /**
     * Closes the current screen at the end of the tick. Closing it inside the Esc key event lets the same
     * key press reach the game and open the pause menu, so screens handle Esc with this and swallow the event.
     */
    public static void closeLater() {
        replaceLater(Minecraft.getInstance().gui.screen(), null);
    }

    /**
     * Shows {@code next} (null for the game) at the end of the tick, unless {@code current} was replaced meanwhile.
     * A server can open a container in that gap, and dropping it here would never tell the server it was closed.
     */
    public static void replaceLater(Screen current, Screen next) {
        Deferred.later(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (current != null && mc.gui.screen() == current) mc.setScreenAndShow(next);
        });
    }
}
