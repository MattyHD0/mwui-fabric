package dev.mwtty.mwui.component.hud;

import dev.mwtty.mwui.core.RoundedBox;
import dev.mwtty.mwui.theme.Colors;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.components.UIContainer;
import gg.essential.elementa.constraints.AdditiveConstraint;
import gg.essential.elementa.constraints.CenterConstraint;
import gg.essential.elementa.constraints.ChildBasedMaxSizeConstraint;
import gg.essential.elementa.constraints.ChildBasedSizeConstraint;
import gg.essential.elementa.constraints.CopyConstraintFloat;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.SiblingConstraint;

import java.awt.Color;

/**
 * Translucent box as big as its content, with the children in a column (or a row). Children need a size of their
 * own: one relative to the panel would depend on itself.
 */
public class HudPanel extends RoundedBox {
    private final UIContainer body = new UIContainer();
    private final boolean horizontal;
    private float gap = 3f, padding = 5f, opacity = 0.75f;
    private float appliedInset = Float.NaN;

    /** Children in a column. */
    public HudPanel() { this(false); }

    private HudPanel(boolean horizontal) {
        this.horizontal = horizontal;
        body.getConstraints().setWidth(horizontal ? new ChildBasedSizeConstraint() : new ChildBasedMaxSizeConstraint());
        body.getConstraints().setHeight(horizontal ? new ChildBasedMaxSizeConstraint() : new ChildBasedSizeConstraint());
        content().addChild(body);
    }

    /** Children side by side, vertically centred. */
    public static HudPanel row() { return new HudPanel(true); }

    public HudPanel add(UIComponent... children) {
        for (UIComponent c : children) {
            body.addChild(c);
            position(c);
        }
        return this;
    }

    private void position(UIComponent c) {
        SiblingConstraint sibling = new SiblingConstraint(gap);
        if (horizontal) {
            c.getConstraints().setX(sibling);
            c.getConstraints().setY(new CenterConstraint());
        } else {
            c.getConstraints().setY(sibling);
        }
    }

    /** Pixels between children (3 by default). */
    public HudPanel gap(float gap) {
        this.gap = gap;
        body.getChildren().forEach(this::position);
        return this;
    }

    /** Pixels around the children (5 by default). */
    public HudPanel padding(float padding) { this.padding = padding; return this; }

    /** How solid the background is, from 0 to 1 (0.75 by default). */
    public HudPanel opacity(float opacity) { this.opacity = opacity; return this; }

    public UIContainer body() { return body; }

    @Override
    protected Color resolveFill(Theme t) { return Colors.alpha(super.resolveFill(t), opacity); }

    /** The border is a box behind the fill, so it must be translucent as well or the fill would not let anything through. */
    @Override
    protected Color resolveBorder(Theme t) { return Colors.alpha(super.resolveBorder(t), opacity * 0.5f); }

    @Override
    protected void restyle(Theme t, boolean animate) {
        super.restyle(t, animate);
        float inset = padding + t.get(Tokens.BORDER_WIDTH);
        if (inset == appliedInset) return;
        appliedInset = inset;
        body.getConstraints().setX(new PixelConstraint(padding));
        body.getConstraints().setY(new PixelConstraint(padding));
        CopyConstraintFloat width = new CopyConstraintFloat(), height = new CopyConstraintFloat();
        width.setConstrainTo(body);
        height.setConstrainTo(body);
        getConstraints().setWidth(new AdditiveConstraint(width, new PixelConstraint(2f * inset)));
        getConstraints().setHeight(new AdditiveConstraint(height, new PixelConstraint(2f * inset)));
    }
}
