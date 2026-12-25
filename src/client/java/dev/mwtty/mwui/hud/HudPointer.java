package dev.mwtty.mwui.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;

/**
 * Runs code with the mouse somewhere else. Elementa and the components read the cursor straight from the game, which
 * is wrong for the HUD twice: scaled elements have coordinates of their own, and elements that are not interactive
 * must not react to it (while playing, the hidden cursor sits in the middle of the screen).
 */
final class HudPointer {
    private static final double AWAY = -1e6;

    private HudPointer() {}

    static void away(Runnable action) { at(AWAY, AWAY, action); }

    /** The cursor as seen from inside an element drawn at {@code scale}. */
    static void scaled(float scale, Runnable action) {
        MouseHandler mouse = Minecraft.getInstance().mouseHandler;
        at(mouse.xpos / scale, mouse.ypos / scale, action);
    }

    private static void at(double x, double y, Runnable action) {
        MouseHandler mouse = Minecraft.getInstance().mouseHandler;
        double oldX = mouse.xpos, oldY = mouse.ypos;
        mouse.xpos = x;
        mouse.ypos = y;
        try {
            action.run();
        } finally {
            // the game moves the cursor itself when the action opened or closed a screen; that must stay, or the
            // camera would jump with the next mouse movement
            if (mouse.xpos == x && mouse.ypos == y) {
                mouse.xpos = oldX;
                mouse.ypos = oldY;
            }
        }
    }
}
