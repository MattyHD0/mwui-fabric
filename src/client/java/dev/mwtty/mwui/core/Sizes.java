package dev.mwtty.mwui.core;

import gg.essential.elementa.UIComponent;
import gg.essential.elementa.UIConstraints;
import gg.essential.elementa.constraints.AdditiveConstraint;
import gg.essential.elementa.constraints.MaxConstraint;
import gg.essential.elementa.constraints.MinConstraint;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;
import gg.essential.elementa.constraints.WidthConstraint;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

public final class Sizes {
    /** Java code cannot call this getter: another one with the same name returns the width as a number. */
    private static final MethodHandle WIDTH;

    static {
        try {
            WIDTH = MethodHandles.publicLookup().findVirtual(UIConstraints.class, "getWidth", MethodType.methodType(WidthConstraint.class));
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private Sizes() {}

    /** Keeps the width {@code c} has now, but never wider than {@code limit}. A width set later replaces both. */
    public static void limitWidth(UIComponent c, WidthConstraint limit) {
        WidthConstraint own;
        try {
            own = (WidthConstraint) WIDTH.invokeExact(c.getConstraints());
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
        c.getConstraints().setWidth(new MinConstraint(own, limit));
    }

    /**
     * 100% of the parent minus {@code pixels}, never below zero. Elementa's renderer throws on a
     * negative-sized rectangle, which "100% - padding" produces while the parent is still 0 wide.
     */
    public static MaxConstraint relativeMinus(float pixels) {
        return new MaxConstraint(
            new AdditiveConstraint(new RelativeConstraint(1f), new PixelConstraint(-pixels)),
            new PixelConstraint(0f));
    }
}
