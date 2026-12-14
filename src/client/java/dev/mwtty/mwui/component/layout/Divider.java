package dev.mwtty.mwui.component.layout;

import dev.mwtty.mwui.core.Animator;
import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.components.UIBlock;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;

import java.awt.Color;

/** Thin separator line in the theme's border colour. */
public class Divider extends MWComponent {
    private final UIBlock line = new UIBlock(new Color(0, 0, 0, 0));

    public Divider() { this(false); }

    public Divider(boolean vertical) {
        getConstraints().setWidth(vertical ? new PixelConstraint(1f) : new RelativeConstraint(1f));
        getConstraints().setHeight(vertical ? new RelativeConstraint(1f) : new PixelConstraint(1f));
        line.getConstraints().setX(new PixelConstraint(0f));
        line.getConstraints().setY(new PixelConstraint(0f));
        line.getConstraints().setWidth(new RelativeConstraint(1f));
        line.getConstraints().setHeight(new RelativeConstraint(1f));
        addChild(line);
    }

    @Override
    protected void restyle(Theme t, boolean animate) {
        Animator.color(line, t.get(Tokens.BORDER), t, animate);
    }
}
