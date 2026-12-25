package dev.mwtty.mwui.hud;

import java.util.Objects;

/**
 * Where a HUD element goes: {@code x} and {@code y} are its distance to the anchor in GUI pixels. From an edge they
 * grow towards the inside of the screen; from the centre, to the right and down.
 */
public record HudPlacement(HudAnchor anchor, float x, float y, float scale) {
    public static final float MIN_SCALE = 0.5f, MAX_SCALE = 3f;

    public HudPlacement {
        Objects.requireNonNull(anchor, "anchor");
        if (!Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(scale)) {
            throw new IllegalArgumentException("Not a position: " + x + ", " + y + ", scale " + scale);
        }
        scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, scale));
    }

    public HudPlacement(HudAnchor anchor, float x, float y) { this(anchor, x, y, 1f); }

    public HudPlacement withScale(float scale) { return new HudPlacement(anchor, x, y, scale); }

    /** Left edge on the screen of an element {@code width} pixels wide (scale included). Never outside the screen. */
    float left(float screenWidth, float width) { return resolve(anchor.fx, x, screenWidth, width); }

    float top(float screenHeight, float height) { return resolve(anchor.fy, y, screenHeight, height); }

    private static float resolve(float f, float offset, float screen, float size) {
        float at = f * (screen - size) + (f == 1f ? -offset : offset);
        return clamp(at, screen, size);
    }

    static float clamp(float at, float screen, float size) { return Math.max(0f, Math.min(at, screen - size)); }

    /** The placement that puts an element at a point of the screen, anchored to whatever is nearest to it. */
    static HudPlacement at(float left, float top, float scale, float screenWidth, float screenHeight, float width, float height) {
        float fx = nearest(left + width / 2f, screenWidth), fy = nearest(top + height / 2f, screenHeight);
        return new HudPlacement(HudAnchor.of(fx, fy), offset(fx, left, screenWidth, width), offset(fy, top, screenHeight, height), scale);
    }

    static float nearest(float center, float screen) {
        return center < screen / 3f ? 0f : center > screen * 2f / 3f ? 1f : 0.5f;
    }

    private static float offset(float f, float at, float screen, float size) {
        float delta = at - f * (screen - size);
        return (f == 1f ? -delta : delta) + 0f; // no -0.0 in the file
    }
}
