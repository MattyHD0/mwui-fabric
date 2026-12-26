package dev.mwtty.mwui.core;

import gg.essential.elementa.UIComponent;
import gg.essential.elementa.constraints.ConstraintType;
import gg.essential.elementa.constraints.HeightConstraint;
import gg.essential.elementa.constraints.resolution.ConstraintVisitor;

/**
 * A text size that never changes and is used as it is. Elementa rounds those of its own constraints to whole pixels of
 * the screen, which suits the font of Minecraft: at GUI scale 2, a text of size 1.25 was drawn with size 1.
 */
record ExactTextScale(float scale) implements HeightConstraint {
    @Override public float getTextScale(UIComponent component) { return scale; }
    @Override public float getHeightImpl(UIComponent component) { return scale; }

    @Override public Float getCachedValue() { return scale; }
    @Override public void setCachedValue(Float value) {}
    @Override public boolean getRecalculate() { return false; }
    @Override public void setRecalculate(boolean recalculate) {}
    @Override public UIComponent getConstrainTo() { return null; }
    @Override public void setConstrainTo(UIComponent component) {}
    @Override public void visitImpl(ConstraintVisitor visitor, ConstraintType type) {}
}
