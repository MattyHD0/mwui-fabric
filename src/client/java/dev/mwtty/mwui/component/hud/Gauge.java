package dev.mwtty.mwui.component.hud;

import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.component.feedback.ProgressBar;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Token;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.constraints.CenterConstraint;
import gg.essential.elementa.constraints.PixelConstraint;

import java.awt.Color;
import java.util.TreeMap;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

/**
 * A bar that follows a 0..1 value of the game and can change colour when it gets low:
 * {@code new Gauge(() -> player.getHealth() / player.getMaxHealth()).below(0.3f, Tokens.DANGER)}.
 */
public class Gauge extends ProgressBar {
    private final Live<Float> source;
    private final TreeMap<Float, Token<Color>> thresholds = new TreeMap<>();
    private Token<Color> color = Tokens.PRIMARY;
    private Token<Color> shown = color;

    public Gauge(DoubleSupplier fraction) {
        super(0f);
        source = new Live<>(() -> {
            double v = fraction.getAsDouble();
            return Double.isNaN(v) ? 0f : (float) Math.max(0d, Math.min(1d, v));
        }, 0f, 0f);
        getConstraints().setWidth(new PixelConstraint(100f));
        barColor(t -> t.get(shown));
    }

    /** Width in GUI pixels (100 by default). */
    public Gauge width(float width) {
        getConstraints().setWidth(new PixelConstraint(width));
        return this;
    }

    /** Colour of the bar while no threshold applies (default {@code PRIMARY}). */
    public Gauge color(Token<Color> color) {
        this.color = color;
        shown = pick();
        return this;
    }

    /** Colour while the value is under {@code fraction}; with several, the lowest one that applies wins. */
    public Gauge below(float fraction, Token<Color> color) {
        thresholds.put(fraction, color);
        shown = pick();
        return this;
    }

    /** Text centred on the bar, which becomes tall enough for it. */
    public Gauge label(Supplier<String> text) {
        Label label = new LiveText(text).shadow(true).color(t -> Color.WHITE);
        label.getConstraints().setX(new CenterConstraint());
        label.getConstraints().setY(new CenterConstraint());
        getConstraints().setHeight(new PixelConstraint(13f));
        content().addChild(label);
        return this;
    }

    private Token<Color> pick() {
        var under = thresholds.higherEntry(source.get());
        return under != null ? under.getValue() : color;
    }

    @Override
    protected void onFrame() {
        super.onFrame();
        if (!source.poll()) return;
        setValue(source.get());
        Token<Color> next = pick();
        if (next == shown) return;
        shown = next;
        refresh(true);
    }
}
