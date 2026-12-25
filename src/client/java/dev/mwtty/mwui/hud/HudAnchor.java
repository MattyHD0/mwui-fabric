package dev.mwtty.mwui.hud;

/** The point of the screen a HUD element is attached to. It keeps its distance to that point at any window size. */
public enum HudAnchor {
    TOP_LEFT(0f, 0f), TOP(0.5f, 0f), TOP_RIGHT(1f, 0f),
    LEFT(0f, 0.5f), CENTER(0.5f, 0.5f), RIGHT(1f, 0.5f),
    BOTTOM_LEFT(0f, 1f), BOTTOM(0.5f, 1f), BOTTOM_RIGHT(1f, 1f);

    /** Position on each axis: 0 is left/top, 0.5 the centre, 1 right/bottom. */
    final float fx, fy;

    HudAnchor(float fx, float fy) {
        this.fx = fx;
        this.fy = fy;
    }

    static HudAnchor of(float fx, float fy) {
        for (HudAnchor a : values()) if (a.fx == fx && a.fy == fy) return a;
        throw new IllegalArgumentException("No anchor at " + fx + ", " + fy);
    }
}
