package dev.mwtty.mwui.component.display;

import dev.mwtty.mwui.core.Animator;
import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.core.TextStyle;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Token;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.components.UIWrappedText;
import gg.essential.elementa.constraints.ChildBasedSizeConstraint;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;

import java.awt.Color;

/** Multi-line text that wraps to the width of its parent. */
public class Paragraph extends MWComponent {
    private final UIWrappedText text;
    private final TextStyle textStyle;
    private Token<Color> colorToken = Tokens.TEXT;

    public Paragraph(String content) {
        text = new UIWrappedText(content, false);
        textStyle = new TextStyle(text);
        text.getConstraints().setX(new PixelConstraint(0f));
        text.getConstraints().setY(new PixelConstraint(0f));
        text.getConstraints().setWidth(new RelativeConstraint(1f));
        text.setChildOf(this);
        getConstraints().setWidth(new RelativeConstraint(1f));
        getConstraints().setHeight(new ChildBasedSizeConstraint());
    }

    public Paragraph color(Token<Color> token) {
        this.colorToken = token;
        return this;
    }

    public Paragraph setText(String content) {
        text.setText(content);
        return this;
    }

    @Override
    protected void restyle(Theme t, boolean animate) {
        textStyle.apply(t, 1f);
        Animator.color(text, t.get(colorToken), t, animate);
    }
}
