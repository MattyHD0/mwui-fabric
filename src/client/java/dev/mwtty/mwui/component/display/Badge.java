package dev.mwtty.mwui.component.display;

import dev.mwtty.mwui.core.RoundedBox;
import dev.mwtty.mwui.theme.Colors;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Token;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.constraints.CenterConstraint;
import gg.essential.elementa.constraints.PixelConstraint;

import java.awt.Color;

/** Small pill with a short text, tinted by tone (neutral, primary, success, warning, danger). */
public class Badge extends RoundedBox {
    public enum Tone {
        NEUTRAL(Tokens.TEXT_MUTED), PRIMARY(Tokens.PRIMARY), SUCCESS(Tokens.SUCCESS),
        WARNING(Tokens.WARNING), DANGER(Tokens.DANGER);
        final Token<Color> color;
        Tone(Token<Color> color) { this.color = color; }
    }

    private final Label label;
    private Tone tone;
    private float appliedWidth = Float.NaN;

    public Badge(String text) { this(text, Tone.NEUTRAL); }

    public Badge(String text, Tone tone) {
        this.tone = tone;
        radiusToken(Tokens.RADIUS_FULL);
        // opaque: the fill is drawn over the border, and two translucent layers would add up
        fill(t -> tint(t, this.tone, 0.18f));
        border(t -> tint(t, this.tone, 0.45f));
        getConstraints().setHeight(new PixelConstraint(16f));
        label = new Label(text).scale(0.85f).color(t -> textColor(t, this.tone));
        label.getConstraints().setX(new CenterConstraint());
        label.getConstraints().setY(new CenterConstraint());
        content().addChild(label);
    }

    private static Color tint(Theme t, Tone tone, float amount) {
        return Colors.mix(t.get(Tokens.SURFACE), t.get(tone.color), amount);
    }

    private static Color textColor(Theme t, Tone tone) {
        return Colors.readable(t.get(tone.color), tint(t, tone, 0.18f), t.get(Tokens.TEXT));
    }

    public Badge setText(String text) { label.setText(text); return this; }

    public Badge tone(Tone tone) {
        this.tone = tone;
        refresh(true);
        return this;
    }

    @Override
    protected void restyle(Theme t, boolean animate) {
        super.restyle(t, animate);
        label.refresh(animate);
    }

    @Override
    protected void onFrame() {
        super.onFrame();
        float w = label.getWidth() + 2f * theme().get(Tokens.SPACING_MD);
        if (w == appliedWidth) return;
        appliedWidth = w;
        getConstraints().setWidth(new PixelConstraint(w));
    }
}
