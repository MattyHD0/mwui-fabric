package dev.mwtty.mwui.component.display;

import dev.mwtty.mwui.core.Animator;
import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.core.TextStyle;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Token;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.components.UIText;
import gg.essential.elementa.constraints.ChildBasedSizeConstraint;
import gg.essential.elementa.constraints.PixelConstraint;

import java.awt.Color;
import java.util.function.Function;

/** Single-line text. Colour comes from a theme token (default {@code TEXT}) or a custom provider. */
public class Label extends MWComponent {
    private final UIText text;
    private final TextStyle textStyle;
    private Function<Theme, Color> colorFn = t -> t.get(Tokens.TEXT);
    private float scale = 1f;
    private boolean display;

    public Label(String content) {
        text = new UIText(content, false);
        textStyle = new TextStyle(text);
        text.getConstraints().setX(new PixelConstraint(0f));
        text.getConstraints().setY(new PixelConstraint(0f));
        text.setChildOf(this);
        getConstraints().setWidth(new ChildBasedSizeConstraint());
        getConstraints().setHeight(new ChildBasedSizeConstraint());
    }

    public static Label heading(String content) {
        return new Label(content).scale(1.25f).display();
    }

    public static Label muted(String content) {
        return new Label(content).color(Tokens.TEXT_MUTED);
    }

    public String getText() { return text.getText(); }

    public Label setText(String content) {
        text.setText(content);
        return this;
    }

    /** Multiplies the theme's font scale. */
    public Label scale(float scale) {
        this.scale = scale;
        return this;
    }

    /** Uses the font for titles of the theme ({@link Tokens#FONT_DISPLAY}). */
    public Label display() {
        display = true;
        return this;
    }

    /** Vanilla text shadow, for text drawn straight over the world. Off by default. */
    public Label shadow(boolean shadow) {
        text.setShadow(shadow);
        return this;
    }

    public Label color(Token<Color> token) {
        this.colorFn = t -> t.get(token);
        return this;
    }

    public Label color(Function<Theme, Color> provider) {
        this.colorFn = provider;
        return this;
    }

    @Override
    protected void restyle(Theme t, boolean animate) {
        textStyle.apply(t, scale, display ? TextStyle.displayFont(t) : t.get(Tokens.FONT));
        Animator.color(text, isDisabled() ? t.get(Tokens.TEXT_DISABLED) : colorFn.apply(t), t, animate);
    }
}
