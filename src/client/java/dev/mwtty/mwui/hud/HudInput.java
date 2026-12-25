package dev.mwtty.mwui.hud;

import gg.essential.universal.UMouse;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

import java.util.List;

/** Hands the mouse to the interactive HUD element under it before the open screen gets it. */
final class HudInput {
    private static boolean initialized;
    /** Has the button held down on it, and keeps the mouse until it is released. */
    private static HudWidget pressed;

    private HudInput() {}

    static void init() {
        if (initialized) return;
        initialized = true;
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
            if (screen instanceof HudEditor editor) {
                ScreenEvents.beforeExtract(screen).register((s, graphics, mx, my, delta) -> editor.drawHud(graphics));
                return;
            }
            ScreenMouseEvents.allowMouseClick(screen).register((s, e) -> !click(e.button()));
            ScreenMouseEvents.allowMouseRelease(screen).register((s, e) -> !release());
            ScreenMouseEvents.allowMouseScroll(screen).register((s, mx, my, dx, dy) -> !scroll(dy));
        });
    }

    private static HudWidget underMouse() {
        Minecraft mc = Minecraft.getInstance();
        Screen screen = mc.gui.screen();
        if (screen == null || mc.level == null) return null;
        double x = UMouse.Scaled.getX(), y = UMouse.Scaled.getY();
        for (ModHud hud : ModHud.all().reversed()) {
            if (!hud.isInteractiveOver(screen) || !hud.isShown(mc)) continue;
            List<HudWidget> widgets = hud.widgets();
            // an open list takes every click: outside of it, to close it
            for (HudWidget w : widgets) if (w.isInteractive() && w.shown(false) && w.root().hasOpenOverlay()) return w;
            for (HudWidget w : widgets.reversed()) if (w.isInteractive() && w.shown(false) && w.contains(x, y)) return w;
        }
        return null;
    }

    /** Called while drawing, once per element. */
    static boolean hasPointer(HudWidget w) {
        if (!w.isInteractive()) return false;
        if (!w.hud().isInteractiveOver(Minecraft.getInstance().gui.screen())) {
            forget(w);
            return false;
        }
        return (pressed != null ? pressed : underMouse()) == w;
    }

    static void forget(HudWidget w) {
        if (pressed == w) pressed = null;
        w.disengage();
    }

    /** The overlay is not being drawn. */
    static void release(ModHud hud) { for (HudWidget w : hud.widgets()) if (w.isInteractive()) forget(w); }

    private static boolean click(int button) {
        HudWidget w = underMouse();
        if (w == null) return false;
        pressed = w;
        w.click(button);
        return true;
    }

    private static boolean release() {
        HudWidget w = pressed;
        if (w == null) return false;
        pressed = null;
        w.release();
        return true;
    }

    private static boolean scroll(double amount) {
        HudWidget w = underMouse();
        if (w == null) return false;
        w.scroll(amount);
        return true;
    }
}
