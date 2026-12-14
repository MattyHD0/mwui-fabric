package dev.mwtty.mwui.component.toggle;

import dev.mwtty.mwui.core.Animator;
import dev.mwtty.mwui.core.RoundedBox;
import dev.mwtty.mwui.state.Observable;
import dev.mwtty.mwui.theme.Colors;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.constraints.CenterConstraint;
import gg.essential.elementa.constraints.PixelConstraint;

import java.awt.Color;

/** On/off switch with an animated thumb. */
public class Toggle extends RoundedBox {
    private static final float WIDTH = 34f, HEIGHT = 18f, THUMB = 12f, INSET = 2f;

    private final Observable<Boolean> value;
    private final RoundedBox thumb = new RoundedBox();
    private boolean styled;

    public Toggle(boolean initial) {
        this.value = Observable.of(initial);
        setFocusable(true);
        radiusToken(Tokens.RADIUS_FULL);
        getConstraints().setWidth(new PixelConstraint(WIDTH));
        getConstraints().setHeight(new PixelConstraint(HEIGHT));

        fill(t -> {
            Color c = value.get() ? t.get(Tokens.PRIMARY) : t.get(Tokens.SURFACE_VARIANT);
            if (isDisabled()) return Colors.mix(c, t.get(Tokens.BACKGROUND), 0.5f);
            return isHovering() ? Colors.mix(c, t.get(Tokens.TEXT), 0.1f) : c;
        });
        border(t -> isFocused() ? t.get(Tokens.BORDER_FOCUS)
            : value.get() ? (isDisabled() ? Colors.mix(t.get(Tokens.PRIMARY), t.get(Tokens.BACKGROUND), 0.5f) : t.get(Tokens.PRIMARY))
            : t.get(Tokens.BORDER));

        thumb.radiusToken(Tokens.RADIUS_FULL)
            .fill(t -> {
                Color c = value.get() ? t.get(Tokens.ON_PRIMARY) : t.get(Tokens.TEXT_MUTED);
                return isDisabled() ? Colors.alpha(c, 0.6f) : c;
            });
        thumb.border(t -> thumb.resolveFillColor(t));
        thumb.getConstraints().setY(new CenterConstraint());
        thumb.getConstraints().setWidth(new PixelConstraint(THUMB));
        thumb.getConstraints().setHeight(new PixelConstraint(THUMB));
        thumb.getConstraints().setX(new PixelConstraint(thumbX(initial)));
        content().addChild(thumb);

        value.onChange(v -> refresh(true));
    }

    public Observable<Boolean> value() { return value; }

    public boolean isOn() { return value.get(); }

    public Toggle setOn(boolean on) {
        value.set(on);
        return this;
    }

    private static float thumbX(boolean on) {
        // content is inset by the 1px border: width - 2
        return on ? WIDTH - 2f - THUMB - INSET : INSET;
    }

    @Override
    protected void clicked() {
        if (!isDisabled()) value.set(!value.get());
    }

    @Override
    protected void restyle(Theme t, boolean animate) {
        super.restyle(t, animate);
        thumb.refresh(animate);
        Animator.x(thumb, thumbX(value.get()), t, animate && styled);
        styled = true;
    }
}
