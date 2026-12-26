package dev.mwtty.mwui.core;

import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Token;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.components.UIContainer;
import gg.essential.elementa.constraints.AdditiveConstraint;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * Rounded rectangle with a border and optional soft shadow, driven by theme tokens. Add children to
 * {@link #content()} (it is inset by the border width). Subclasses override {@link #resolveFill} /
 * {@link #resolveBorder} to react to state (hover, focus, ...).
 */
public class RoundedBox extends MWComponent {
    private static final int SHADOW_LAYERS = 12;
    private static final float SHADOW_STEP = 1f; // px each layer grows past the previous one

    private final PixelRoundedRect border = new PixelRoundedRect();
    private final PixelRoundedRect fill = new PixelRoundedRect();
    private final UIContainer content = new UIContainer();
    private final List<PixelRoundedRect> shadow = new ArrayList<>();

    private Token<Color> fillToken = Tokens.SURFACE;
    private Token<Color> borderToken = Tokens.BORDER;
    private Token<Float> radiusToken = Tokens.RADIUS_MD;

    private java.util.function.Function<Theme, Color> fillFn;
    private java.util.function.Function<Theme, Color> borderFn;

    private boolean hollowBorder;
    private float themeRadius;
    private float themeBorderWidth = Float.NaN;
    private float appliedRadius = Float.NaN;
    private float appliedBorderWidth = Float.NaN;

    public RoundedBox() {
        border.getConstraints().setX(new PixelConstraint(0f));
        border.getConstraints().setY(new PixelConstraint(0f));
        border.getConstraints().setWidth(new RelativeConstraint(1f));
        border.getConstraints().setHeight(new RelativeConstraint(1f));
        border.setChildOf(this);

        fill.setChildOf(border);
        content.getConstraints().setX(new PixelConstraint(0f));
        content.getConstraints().setY(new PixelConstraint(0f));
        content.getConstraints().setWidth(new RelativeConstraint(1f));
        content.getConstraints().setHeight(new RelativeConstraint(1f));
        content.setChildOf(fill);
    }

    /** Container for this box's children, inside the border. */
    public final UIContainer content() { return content; }

    public RoundedBox fillToken(Token<Color> token) { this.fillToken = token; return this; }

    public RoundedBox borderToken(Token<Color> token) { this.borderToken = token; return this; }

    public RoundedBox radiusToken(Token<Float> token) { this.radiusToken = token; return this; }

    /** Computes the fill from the theme (and whatever state the caller captures); call {@code refresh} after state changes. */
    public RoundedBox fill(java.util.function.Function<Theme, Color> fn) { this.fillFn = fn; return this; }

    public RoundedBox border(java.util.function.Function<Theme, Color> fn) { this.borderFn = fn; return this; }

    /**
     * Draws the border only around the fill instead of as a box behind it. For boxes with a see-through fill, where
     * the border colour (such as the focus one) would otherwise cover the whole box.
     */
    public RoundedBox hollowBorder(boolean hollow) {
        this.hollowBorder = hollow;
        appliedBorderWidth = Float.NaN; // apply it in the next frame
        return this;
    }

    /** Soft drop shadow made of a few translucent layers behind the box. */
    public RoundedBox shadow(boolean enabled) {
        if (enabled == !shadow.isEmpty()) return this;
        if (!enabled) {
            shadow.forEach(this::removeChild);
            shadow.clear();
            return this;
        }
        for (int k = SHADOW_LAYERS; k >= 1; k--) {
            PixelRoundedRect layer = new PixelRoundedRect();
            float grow = SHADOW_STEP * k;
            layer.getConstraints().setX(new PixelConstraint(-grow));
            layer.getConstraints().setY(new PixelConstraint(-grow + 3f)); // light falls from above
            layer.getConstraints().setWidth(new AdditiveConstraint(new RelativeConstraint(1f), new PixelConstraint(2f * grow)));
            layer.getConstraints().setHeight(new AdditiveConstraint(new RelativeConstraint(1f), new PixelConstraint(2f * grow)));
            insertChildAt(layer, 0);
            shadow.add(layer);
        }
        return this;
    }

    /** The current fill colour for {@code t}; lets a border mirror the fill (borderless look). */
    public final Color resolveFillColor(Theme t) { return resolveFill(t); }

    protected Color resolveFill(Theme t) { return fillFn != null ? fillFn.apply(t) : t.get(fillToken); }

    protected Color resolveBorder(Theme t) { return borderFn != null ? borderFn.apply(t) : t.get(borderToken); }

    @Override
    protected void restyle(Theme t, boolean animate) {
        themeRadius = t.get(radiusToken);
        themeBorderWidth = t.get(Tokens.BORDER_WIDTH);
        Animator.color(border, resolveBorder(t), t, animate);
        Animator.color(fill, resolveFill(t), t, animate);
        Color shadowColor = t.get(Tokens.SHADOW);
        for (int i = 0; i < shadow.size(); i++) {
            // Layers overlap, so alpha accumulates towards the box. Weights fall off linearly with distance
            // (so the accumulated alpha eases out to zero at the edge) and sum to 1.
            int k = SHADOW_LAYERS - i; // list index 0 is the outermost layer
            float weight = 2f * (SHADOW_LAYERS - k + 1) / (SHADOW_LAYERS * (SHADOW_LAYERS + 1f));
            float a = Math.min(1f, shadowColor.getAlpha() / 255f * 1.2f) * weight;
            Animator.color(shadow.get(i), dev.mwtty.mwui.theme.Colors.alpha(shadowColor, a), t, animate);
        }
    }

    @Override
    protected void onFrame() {
        applyGeometry();
    }

    /**
     * The fill is inset by the border. The radius is limited to half the smaller side (so RADIUS_FULL gives a pill) when
     * it is drawn, not here: a box that only learns its size in this frame would show square corners for one frame.
     */
    private void applyGeometry() {
        float r = themeRadius;
        float bw = themeBorderWidth;
        if (r == appliedRadius && bw == appliedBorderWidth) return;
        appliedRadius = r;
        appliedBorderWidth = bw;

        border.setRadius(r);
        border.setOutline(hollowBorder ? bw : Float.NaN);
        fill.setRadius(Math.max(0f, r - bw));
        fill.getConstraints().setX(new PixelConstraint(bw));
        fill.getConstraints().setY(new PixelConstraint(bw));
        fill.getConstraints().setWidth(Sizes.relativeMinus(2f * bw));
        fill.getConstraints().setHeight(Sizes.relativeMinus(2f * bw));
        for (int i = 0; i < shadow.size(); i++) {
            shadow.get(i).setRadius(r + SHADOW_STEP * (SHADOW_LAYERS - i));
        }
    }
}
