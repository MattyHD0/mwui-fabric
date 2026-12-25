package dev.mwtty.mwui.hud;

import java.util.ArrayList;
import java.util.List;

/** Moves and resizes several elements as one block, which never leaves the screen. */
final class HudGroup {
    /** Position and size on the screen, scale included. */
    record Box(float left, float top, float width, float height, float scale) {
        float right() { return left + width; }

        float bottom() { return top + height; }

        HudPlacement placement(float screenWidth, float screenHeight) {
            return HudPlacement.at(left, top, scale, screenWidth, screenHeight, width, height);
        }
    }

    private HudGroup() {}

    /** The smallest box around all of them. */
    static Box bounds(List<Box> boxes) {
        float l = Float.MAX_VALUE, t = Float.MAX_VALUE, r = -Float.MAX_VALUE, b = -Float.MAX_VALUE;
        for (Box x : boxes) {
            l = Math.min(l, x.left);
            t = Math.min(t, x.top);
            r = Math.max(r, x.right());
            b = Math.max(b, x.bottom());
        }
        return new Box(l, t, r - l, b - t, 1f);
    }

    /** Puts the top left corner of the block at a point, or as near as the screen allows. */
    static List<Box> moveTo(List<Box> boxes, float left, float top, float screenWidth, float screenHeight) {
        Box all = bounds(boxes);
        float dx = HudPlacement.clamp(left, screenWidth, all.width) - all.left;
        float dy = HudPlacement.clamp(top, screenHeight, all.height) - all.top;
        List<Box> out = new ArrayList<>();
        for (Box b : boxes) out.add(new Box(b.left + dx, b.top + dy, b.width, b.height, b.scale));
        return out;
    }

    /**
     * Multiplies all sizes and the gaps between them, so the block keeps its proportions. It grows away from the
     * nearest edge, and stops when one element reaches its limit or the block fills the screen.
     */
    static List<Box> resize(List<Box> boxes, float factor, float screenWidth, float screenHeight) {
        Box all = bounds(boxes);
        float f = factor;
        if (f > 1f) f = Math.min(f, Math.max(1f, Math.min(screenWidth / all.width, screenHeight / all.height)));
        for (Box b : boxes) f = f > 1f ? Math.min(f, HudPlacement.MAX_SCALE / b.scale) : Math.max(f, HudPlacement.MIN_SCALE / b.scale);
        float x = all.left + HudPlacement.nearest(all.left + all.width / 2f, screenWidth) * all.width;
        float y = all.top + HudPlacement.nearest(all.top + all.height / 2f, screenHeight) * all.height;
        List<Box> out = new ArrayList<>();
        for (Box b : boxes) out.add(new Box(x + (b.left - x) * f, y + (b.top - y) * f, b.width * f, b.height * f, b.scale * f));
        Box now = bounds(out);
        return moveTo(out, now.left, now.top, screenWidth, screenHeight);
    }
}
