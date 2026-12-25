package dev.mwtty.mwui.test;

import dev.mwtty.mwui.component.feedback.OverlayBox;
import dev.mwtty.mwui.component.feedback.Spinner;
import dev.mwtty.mwui.component.hud.Gauge;
import dev.mwtty.mwui.core.PixelRoundedRect;
import dev.mwtty.mwui.screen.MWScreen;
import gg.essential.elementa.UIComponent;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Finds components that are drawn with one geometry when they appear and with another a few frames later, which the
 * player sees as a flicker: compares the first frame of each one with how it ends up.
 */
final class FirstFrames {
    /** Position relative to the parent, size and corner radius (limited as it is when drawn). */
    private record Look(float x, float y, float w, float h, float radius) {
        boolean near(Look o) {
            return Math.abs(x - o.x) < 0.3f && Math.abs(y - o.y) < 0.3f && Math.abs(w - o.w) < 0.3f
                && Math.abs(h - o.h) < 0.3f && Math.abs(radius - o.radius) < 0.3f;
        }

        @Override
        public String toString() { return String.format(java.util.Locale.ROOT, "[%.1f,%.1f %.1fx%.1f r%.1f]", x, y, w, h, radius); }
    }

    private static Map<UIComponent, List<Look>> seen;
    private static boolean registered;

    private FirstFrames() {}

    static void start() {
        seen = new IdentityHashMap<>();
        if (registered) return;
        registered = true;
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
            if (screen instanceof MWScreen s) ScreenEvents.beforeExtract(screen).register((a, g, x, y, d) -> { if (seen != null) record(s.root(), null); });
        });
    }

    /** Runs before a frame is drawn, so it sees the previous one; what was not there yet has not been drawn. */
    private static void record(UIComponent c, UIComponent parent) {
        List<Look> looks = seen.get(c);
        if (looks == null) seen.put(c, new ArrayList<>());
        else looks.add(look(c, parent));
        for (UIComponent child : c.getChildren()) record(child, c);
    }

    private static Look look(UIComponent c, UIComponent parent) {
        boolean slides = c instanceof OverlayBox || parent == null;
        float w = c.getWidth(), h = c.getHeight(), radius = 0f;
        if (c instanceof PixelRoundedRect) {
            try {
                var field = PixelRoundedRect.class.getDeclaredField("radius");
                field.setAccessible(true);
                radius = Math.min(field.getFloat(c), Math.min(w, h) / 2f);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
        return new Look(slides ? 0f : c.getLeft() - parent.getLeft(), slides ? 0f : c.getTop() - parent.getTop(), w, h, radius);
    }

    /** One line for each component that changed after it was first drawn. */
    static List<String> stop() {
        List<String> out = new ArrayList<>();
        seen.forEach((c, looks) -> {
            if (looks.isEmpty() || c instanceof Spinner || inGauge(c) || !c.getHasParent()) return;
            Look last = looks.getLast();
            int frames = 0;
            for (int i = 0; i < looks.size(); i++) if (!looks.get(i).near(last)) frames = i + 1;
            if (frames > 0) out.add(path(c) + " " + looks.getFirst() + " -> " + last + " after " + frames + " frames");
        });
        if (seen.values().stream().noneMatch(looks -> looks.size() > 5)) out.add("nothing was drawn");
        out.sort(null);
        seen = null;
        return out;
    }

    /** Gauges fill up from zero on purpose. */
    private static boolean inGauge(UIComponent c) {
        for (UIComponent p = c; p.getHasParent() && p.getParent() != p; p = p.getParent()) if (p.getParent() instanceof Gauge) return true;
        return false;
    }

    private static String path(UIComponent c) {
        StringBuilder sb = new StringBuilder(name(c));
        UIComponent p = c;
        for (int i = 0; i < 9 && p.getHasParent() && p.getParent() != p; i++) {
            p = p.getParent();
            if (p.getClass().getName().startsWith("dev.mwtty") && !(p instanceof PixelRoundedRect)) sb.insert(0, name(p) + ">");
        }
        return sb.toString();
    }

    private static String name(UIComponent c) {
        String n = c.getClass().getSimpleName();
        if (n.isEmpty()) n = c.getClass().getSuperclass().getSimpleName();
        return c instanceof gg.essential.elementa.components.UIText t ? n + "'" + t.getText() + "'" : n;
    }
}
