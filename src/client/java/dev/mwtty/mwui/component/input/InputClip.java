package dev.mwtty.mwui.component.input;

import gg.essential.elementa.UIComponent;
import gg.essential.elementa.components.UIContainer;
import gg.essential.elementa.components.input.AbstractTextInput;
import gg.essential.elementa.constraints.AdditiveConstraint;
import gg.essential.elementa.constraints.CopyConstraintFloat;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.effects.ScissorEffect;

final class InputClip {
    /** How far accents and tails may reach over the line. Those of the font of Minecraft fit in it, other fonts are taller. */
    private static final float MARGIN = 3f;

    private InputClip() {}

    /** Adds {@code input} to {@code parent} and clips it {@link #MARGIN} above and below its own box, instead of exactly at it. */
    static void add(UIComponent parent, AbstractTextInput input) {
        UIContainer area = new UIContainer();
        area.getConstraints().setX(copy(input));
        area.getConstraints().setY(new AdditiveConstraint(copy(input), new PixelConstraint(-MARGIN)));
        area.getConstraints().setWidth(copy(input));
        area.getConstraints().setHeight(new AdditiveConstraint(copy(input), new PixelConstraint(2f * MARGIN)));
        parent.addChild(area); // below the input, which gets the clicks
        parent.addChild(input);
        input.removeEffect(ScissorEffect.class);
        input.enableEffect(new ScissorEffect(area));
    }

    private static CopyConstraintFloat copy(UIComponent of) {
        CopyConstraintFloat constraint = new CopyConstraintFloat();
        constraint.setConstrainTo(of);
        return constraint;
    }
}
