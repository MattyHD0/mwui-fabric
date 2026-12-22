package dev.mwtty.mwui.component.display;

import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.core.RoundedBox;
import dev.mwtty.mwui.theme.Colors;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.constraints.CenterConstraint;
import gg.essential.elementa.constraints.PixelConstraint;

import java.awt.Color;

/** Pill-shaped tag; with {@link #onRemove} it shows a small "x" that removes it. */
public class Chip extends RoundedBox {
    private final Label label;
    private final Close close;
    private Runnable onRemove;
    private float appliedWidth = Float.NaN;

    public Chip(String text) {
        radiusToken(Tokens.RADIUS_FULL);
        fill(t -> t.get(Tokens.SURFACE_VARIANT));
        getConstraints().setHeight(new PixelConstraint(20f));
        label = new Label(text);
        label.getConstraints().setX(new PixelConstraint(8f));
        label.getConstraints().setY(new CenterConstraint());
        content().addChild(label);
        close = new Close();
    }

    /** Width of a chip with this text, for laying chips out without creating them. */
    public static float widthOf(String text, boolean removable, Theme t) {
        return width(gg.essential.universal.UGraphics.getStringWidth(text) * t.get(Tokens.FONT_SCALE), removable)
            + 2f * t.get(Tokens.BORDER_WIDTH);
    }

    private static float width(float label, boolean removable) { return 8f + label + (removable ? 4f + 14f + 3f : 8f); }

    public Chip setText(String text) { label.setText(text); return this; }

    /** Shows the remove button and runs {@code action} when it is clicked. */
    public Chip onRemove(Runnable action) {
        this.onRemove = action;
        if (!close.getHasParent()) content().addChild(close);
        return this;
    }

    /** Detaches this chip from its parent (at the end of the tick, never mid-event). */
    public void remove() {
        dev.mwtty.mwui.core.Deferred.later(() -> {
            if (getHasParent()) getParent().removeChild(this);
        });
    }

    @Override
    protected Color resolveBorder(Theme t) { return t.get(Tokens.BORDER); }

    @Override
    protected void restyle(Theme t, boolean animate) {
        super.restyle(t, animate);
        label.refresh(animate);
        close.refresh(animate);
    }

    @Override
    protected void onFrame() {
        super.onFrame();
        float w = width(label.getWidth(), onRemove != null);
        if (w == appliedWidth) return;
        appliedWidth = w;
        getConstraints().setWidth(new PixelConstraint(w + 2f * theme().get(Tokens.BORDER_WIDTH)));
        close.getConstraints().setX(new PixelConstraint(8f + label.getWidth() + 4f));
    }

    private final class Close extends MWComponent {
        private final Label x = new Label("x").color(t -> isHovering() ? t.get(Tokens.DANGER) : t.get(Tokens.TEXT_MUTED));

        Close() {
            setFocusable(true);
            getConstraints().setY(new CenterConstraint());
            getConstraints().setWidth(new PixelConstraint(14f));
            getConstraints().setHeight(new PixelConstraint(14f));
            x.getConstraints().setX(new CenterConstraint());
            x.getConstraints().setY(new CenterConstraint());
            addChild(x);
        }

        @Override
        protected void clicked() { if (onRemove != null && !isDisabled()) onRemove.run(); }

        @Override
        protected void restyle(Theme t, boolean animate) { x.refresh(animate); }
    }
}
