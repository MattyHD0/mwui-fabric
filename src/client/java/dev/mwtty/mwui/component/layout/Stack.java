package dev.mwtty.mwui.component.layout;

import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Token;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.constraints.CenterConstraint;
import gg.essential.elementa.constraints.ChildBasedMaxSizeConstraint;
import gg.essential.elementa.constraints.ChildBasedSizeConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;
import gg.essential.elementa.constraints.SiblingConstraint;

/**
 * Lays children out in a row or column with a gap taken from the theme (default {@code SPACING_MD}).
 * Add children with {@link #add}; only the stacking axis is set, so you still control the other one.
 */
public class Stack extends MWComponent {
    public enum Direction { VERTICAL, HORIZONTAL }

    private final Direction direction;
    private Token<Float> gapToken = Tokens.SPACING_MD;
    private Float explicitGap;
    private float gap = Tokens.SPACING_MD.defaultValue();

    public Stack(Direction direction) {
        this.direction = direction;
        if (direction == Direction.VERTICAL) {
            getConstraints().setWidth(new RelativeConstraint(1f));
        } else {
            getConstraints().setWidth(new ChildBasedSizeConstraint());
        }
        getConstraints().setHeight(direction == Direction.VERTICAL ? new ChildBasedSizeConstraint() : new ChildBasedMaxSizeConstraint());
    }

    public static Stack vertical() { return new Stack(Direction.VERTICAL); }

    public static Stack horizontal() { return new Stack(Direction.HORIZONTAL); }

    public Stack gap(float pixels) {
        explicitGap = pixels;
        applyGap(pixels);
        return this;
    }

    public Stack gap(Token<Float> token) {
        gapToken = token;
        explicitGap = null;
        return this;
    }

    public Stack add(UIComponent... children) {
        for (UIComponent c : children) {
            addChild(c);
            position(c);
        }
        return this;
    }

    private void position(UIComponent c) {
        SiblingConstraint sibling = new SiblingConstraint(gap);
        if (direction == Direction.VERTICAL) c.getConstraints().setY(sibling);
        else {
            c.getConstraints().setX(sibling);
            c.getConstraints().setY(new CenterConstraint());
        }
    }

    private void applyGap(float next) {
        gap = next;
        for (UIComponent c : getChildren()) position(c);
    }

    @Override
    protected void restyle(Theme t, boolean animate) {
        float next = explicitGap != null ? explicitGap : t.get(gapToken);
        if (next != gap) applyGap(next);
    }
}
