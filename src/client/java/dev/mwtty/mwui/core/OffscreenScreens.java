package dev.mwtty.mwui.core;

import gg.essential.universal.UScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.Util;

/**
 * Frees what the screens that are drawn without being open keep in the GPU, like a panel over a container. The game
 * never tells them that they were removed, so this does it once they stop being drawn. Drawing one again creates it all
 * again.
 */
public final class OffscreenScreens {
    private static final long IDLE_MILLIS = 1000;
    private static final IdleTracker<UScreen> DRAWN = new IdleTracker<>(IDLE_MILLIS);

    private OffscreenScreens() {}

    /** Call it on each frame of a screen. The open one is left to the game. */
    public static void drawn(UScreen screen) {
        if (Minecraft.getInstance().gui.screen() != screen) DRAWN.used(screen, Util.getMillis());
    }

    /** Once a tick. A screen that was opened meanwhile is no longer released here. */
    public static void release() {
        Screen open = Minecraft.getInstance().gui.screen();
        DRAWN.sweep(Util.getMillis(), screen -> screen == open, UScreen::removed);
    }
}
