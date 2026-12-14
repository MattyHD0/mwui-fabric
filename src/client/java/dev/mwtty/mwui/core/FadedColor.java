package dev.mwtty.mwui.core;

import gg.essential.elementa.UIComponent;
import gg.essential.elementa.constraints.ColorConstraint;
import gg.essential.elementa.constraints.ConstraintType;
import gg.essential.elementa.constraints.SuperConstraint;
import gg.essential.elementa.constraints.resolution.ConstraintVisitor;

import java.awt.Color;
import java.util.function.Supplier;

/**
 * Wraps another colour constraint and scales its alpha by a live factor, so a whole component subtree can
 * fade in or out without every component knowing about it. The wrapped constraint keeps animating underneath.
 */
public final class FadedColor implements ColorConstraint {
    private final ColorConstraint delegate;
    private final Object owner;
    private final Supplier<Float> alpha;
    private Color cached;
    private UIComponent constrainTo;

    public FadedColor(ColorConstraint delegate, Object owner, Supplier<Float> alpha) {
        this.delegate = delegate;
        this.owner = owner;
        this.alpha = alpha;
    }

    public Object owner() { return owner; }

    @Override
    public Color getColorImpl(UIComponent component) {
        Color c = delegate.getColor(component);
        float a = Math.max(0f, Math.min(1f, alpha.get()));
        return a >= 1f ? c : new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.round(c.getAlpha() * a));
    }

    @Override public Color getCachedValue() { return cached; }
    @Override public void setCachedValue(Color value) { cached = value; }
    /** Always stale: the factor changes every frame. */
    @Override public boolean getRecalculate() { return true; }
    @Override public void setRecalculate(boolean recalculate) {}
    @Override public UIComponent getConstrainTo() { return constrainTo; }
    @Override public void setConstrainTo(UIComponent component) { constrainTo = component; }

    @Override
    public void animationFrame() { delegate.animationFrame(); }

    @Override
    public SuperConstraint<Color> to(UIComponent component) {
        delegate.to(component);
        constrainTo = component;
        return this;
    }

    @Override public void visitImpl(ConstraintVisitor visitor, ConstraintType type) { delegate.visit(visitor, type, true); }
}
