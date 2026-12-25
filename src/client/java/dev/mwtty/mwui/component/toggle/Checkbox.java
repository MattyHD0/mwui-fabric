package dev.mwtty.mwui.component.toggle;

import dev.mwtty.mwui.component.display.Icon;
import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.core.RoundedBox;
import dev.mwtty.mwui.state.Observable;
import dev.mwtty.mwui.theme.Colors;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.constraints.CenterConstraint;
import gg.essential.elementa.constraints.PixelConstraint;

import java.awt.Color;

/** Checkbox with an optional label and an indeterminate (dash) state. */
public class Checkbox extends MWComponent {
    private static final float BOX = 16f;

    private final Observable<Boolean> value;
    private final RoundedBox box = new RoundedBox();
    private final Icon check, dash;
    private final Label text;
    private boolean indeterminate;
    private float appliedWidth = Float.NaN;

    public Checkbox(boolean initial) { this(null, initial); }

    public Checkbox(String label, boolean initial) {
        this.value = Observable.of(initial);
        setFocusable(true);
        getConstraints().setWidth(new PixelConstraint(BOX));
        getConstraints().setHeight(new PixelConstraint(BOX));

        box.radiusToken(Tokens.RADIUS_SM)
            .fill(t -> isDisabled() ? t.get(Tokens.SURFACE_VARIANT) : markVisible() ? accent(t) : t.get(Tokens.SURFACE))
            .border(t -> isFocused() ? t.get(Tokens.BORDER_FOCUS)
                : markVisible() ? accent(t)
                : isHovering() ? Colors.mix(t.get(Tokens.BORDER), t.get(Tokens.TEXT), 0.3f) : t.get(Tokens.BORDER));
        box.getConstraints().setX(new PixelConstraint(0f));
        box.getConstraints().setY(new CenterConstraint());
        box.getConstraints().setWidth(new PixelConstraint(BOX));
        box.getConstraints().setHeight(new PixelConstraint(BOX));
        addChild(box);

        check = mark(Icon.Glyph.CHECK, 10f, () -> isChecked() && !isIndeterminate());
        dash = mark(Icon.Glyph.MINUS, 10f, this::isIndeterminate);

        if (label != null) {
            text = new Label(label);
            text.getConstraints().setX(new PixelConstraint(BOX + 8f));
            text.getConstraints().setY(new CenterConstraint());
            addChild(text);
        } else {
            text = null;
        }
        value.onChange(v -> refresh(true));
    }

    private Icon mark(Icon.Glyph glyph, float size, java.util.function.BooleanSupplier visible) {
        Icon icon = new Icon(glyph, size).color(t -> {
            Color on = isDisabled() ? Colors.alpha(t.get(Tokens.ON_PRIMARY), 0.6f) : t.get(Tokens.ON_PRIMARY);
            return visible.getAsBoolean() ? on : Colors.transparent(on);
        });
        icon.getConstraints().setX(new CenterConstraint());
        icon.getConstraints().setY(new CenterConstraint());
        box.content().addChild(icon);
        return icon;
    }

    public Observable<Boolean> value() { return value; }

    public boolean isChecked() { return value.get(); }

    public Checkbox setChecked(boolean checked) {
        indeterminate = false;
        value.set(checked);
        return this;
    }

    public boolean isIndeterminate() { return indeterminate; }

    public Checkbox setIndeterminate(boolean indeterminate) {
        this.indeterminate = indeterminate;
        refresh(true);
        return this;
    }

    private boolean markVisible() { return indeterminate || value.get(); }

    private Color accent(Theme t) {
        Color c = t.get(Tokens.PRIMARY);
        return isDisabled() ? Colors.mix(c, t.get(Tokens.BACKGROUND), 0.55f) : c;
    }

    @Override
    protected void clicked() {
        if (isDisabled()) return;
        if (indeterminate) {
            indeterminate = false;
            value.set(true);
            refresh(true);
        } else {
            value.set(!value.get());
        }
    }

    /** Sized from the measured label each frame (a ChildBasedSizeConstraint came out too narrow). */
    @Override
    protected void onFrame() {
        float w = text == null ? BOX : BOX + 8f + text.getWidth();
        if (w == appliedWidth) return;
        appliedWidth = w;
        getConstraints().setWidth(new PixelConstraint(w));
    }

    @Override
    protected void restyle(Theme t, boolean animate) {
        box.refresh(animate);
        check.refresh(animate);
        dash.refresh(animate);
    }
}
