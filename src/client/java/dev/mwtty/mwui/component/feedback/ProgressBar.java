package dev.mwtty.mwui.component.feedback;

import dev.mwtty.mwui.core.Animator;
import dev.mwtty.mwui.core.RoundedBox;
import dev.mwtty.mwui.state.Observable;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;

/** Thin pill-shaped bar showing a 0..1 fraction. The fill animates when the value changes. */
public class ProgressBar extends RoundedBox {
    private final Observable<Float> value;
    private final RoundedBox bar = new RoundedBox();

    public ProgressBar(float initial) {
        value = Observable.of(clamp(initial));
        radiusToken(Tokens.RADIUS_FULL);
        fillToken(Tokens.SURFACE_VARIANT);
        getConstraints().setHeight(new PixelConstraint(8f));

        bar.radiusToken(Tokens.RADIUS_FULL)
            .fill(t -> t.get(Tokens.PRIMARY))
            .border(t -> t.get(Tokens.PRIMARY));
        bar.getConstraints().setX(new PixelConstraint(0f));
        bar.getConstraints().setY(new PixelConstraint(0f));
        bar.getConstraints().setWidth(new RelativeConstraint(value.get()));
        bar.getConstraints().setHeight(new RelativeConstraint(1f));
        content().addChild(bar);
        value.onChange(v -> Animator.width(bar, new RelativeConstraint(v), theme(), true));
    }

    private static float clamp(float v) { return Math.max(0f, Math.min(1f, v)); }

    /** Colour of the filled part (default {@code PRIMARY}); call {@code refresh} when what it depends on changes. */
    public ProgressBar barColor(java.util.function.Function<Theme, java.awt.Color> color) {
        bar.fill(color).border(color);
        return this;
    }

    /** Fraction in 0..1. */
    public Observable<Float> value() { return value; }

    public ProgressBar setValue(float fraction) {
        value.set(clamp(fraction));
        return this;
    }

    @Override
    protected void restyle(Theme t, boolean animate) {
        super.restyle(t, animate);
        bar.refresh(animate);
    }
}
