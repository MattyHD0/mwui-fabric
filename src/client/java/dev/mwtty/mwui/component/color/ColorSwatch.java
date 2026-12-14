package dev.mwtty.mwui.component.color;

import dev.mwtty.mwui.component.feedback.Popover;
import dev.mwtty.mwui.core.RoundedBox;
import dev.mwtty.mwui.state.Observable;
import dev.mwtty.mwui.theme.Colors;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.constraints.PixelConstraint;

import java.awt.Color;

/** Small colour chip; clicking it opens a {@link ColorPicker} in a popover bound to {@link #value()}. */
public class ColorSwatch extends RoundedBox {
    private final Observable<Color> value;
    private final boolean withAlpha;
    private Popover popover;

    public ColorSwatch(Color initial) { this(initial, true); }

    public ColorSwatch(Color initial, boolean withAlpha) {
        this.value = Observable.of(initial);
        this.withAlpha = withAlpha;
        setFocusable(true);
        radiusToken(Tokens.RADIUS_SM);
        getConstraints().setWidth(new PixelConstraint(32f));
        getConstraints().setHeight(new PixelConstraint(20f));
        value.onChange(c -> refresh(true));
    }

    public Observable<Color> value() { return value; }

    public Color getColor() { return value.get(); }

    @Override
    protected void clicked() {
        if (isDisabled()) return;
        if (popover == null) {
            ColorPicker picker = new ColorPicker(value.get(), withAlpha);
            value.link(picker.value());
            popover = new Popover();
            popover.onClose(() -> refresh(true));
            popover.autoHeight();
            popover.getConstraints().setWidth(new PixelConstraint(ColorPicker.WIDTH + 2f * 4f + 2f));
            popover.add(picker);
        }
        if (popover.isOpen()) popover.close();
        else popover.show(this);
        refresh(true);
    }

    @Override
    protected Color resolveFill(Theme t) { return value.get(); }

    @Override
    protected Color resolveBorder(Theme t) {
        if (isFocused() || (popover != null && popover.isOpen())) return t.get(Tokens.BORDER_FOCUS);
        return isHovering() ? Colors.mix(t.get(Tokens.BORDER), t.get(Tokens.TEXT), 0.4f) : t.get(Tokens.BORDER);
    }
}
