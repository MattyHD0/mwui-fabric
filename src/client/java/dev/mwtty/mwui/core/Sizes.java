package dev.mwtty.mwui.core;

import gg.essential.elementa.constraints.AdditiveConstraint;
import gg.essential.elementa.constraints.MaxConstraint;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;

public final class Sizes {
    private Sizes() {}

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
