package dev.mwtty.mwui.component.select;

import dev.mwtty.mwui.component.display.Icon;
import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.core.RoundedBox;
import dev.mwtty.mwui.state.Observable;
import dev.mwtty.mwui.theme.Colors;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.constraints.CenterConstraint;
import gg.essential.elementa.constraints.PixelConstraint;

import java.awt.Color;
import java.util.List;
import java.util.function.Function;

/**
 * Compact selector that steps through a short list: click (left third = previous) or Enter/Space for the
 * next value, Left/Right arrow keys for previous/next. Wraps around.
 */
public class EnumCycler<T> extends RoundedBox {
    private final List<T> items;
    private final Function<T, String> labeler;
    private final Observable<T> value;
    private final Label label;
    private final Icon left = new Icon(Icon.Glyph.CHEVRON_LEFT).color(Tokens.TEXT_MUTED);
    private final Icon right = new Icon(Icon.Glyph.CHEVRON_RIGHT).color(Tokens.TEXT_MUTED);
    private float appliedWidth = Float.NaN, appliedHeight = Float.NaN;
    private final float minWidth;
    private float pressX = Float.NaN;

    public EnumCycler(List<T> items, T initial) { this(items, initial, String::valueOf, 90f); }

    public EnumCycler(List<T> items, T initial, Function<T, String> labeler, float minWidth) {
        if (items.isEmpty()) throw new IllegalArgumentException("items must not be empty");
        this.items = List.copyOf(items);
        this.labeler = labeler;
        this.minWidth = minWidth;
        this.value = Observable.of(initial);
        setFocusable(true);
        label = new Label(labeler.apply(initial));
        label.getConstraints().setX(new CenterConstraint());
        label.getConstraints().setY(new CenterConstraint());
        left.getConstraints().setX(new PixelConstraint(5f));
        left.getConstraints().setY(new CenterConstraint());
        right.getConstraints().setX(new PixelConstraint(5f, true, false));
        right.getConstraints().setY(new CenterConstraint());
        content().addChild(label);
        content().addChild(left);
        content().addChild(right);
        value.onChange(v -> label.setText(labeler.apply(v)));
        onMouseClick((c, ev) -> { pressX = ev.getAbsoluteX(); return kotlin.Unit.INSTANCE; });
    }

    public Observable<T> value() { return value; }

    public EnumCycler<T> step(int delta) {
        int i = Math.max(0, items.indexOf(value.get()));
        value.set(items.get(Math.floorMod(i + delta, items.size())));
        return this;
    }

    @Override
    protected void clicked() {
        if (isDisabled()) return;
        // a click on the left third goes back, anywhere else (or Enter/Space) goes forward
        boolean back = !Float.isNaN(pressX) && pressX < getLeft() + getWidth() / 3f;
        pressX = Float.NaN;
        step(back ? -1 : 1);
    }

    @Override
    protected void onKey(char ch, int keyCode) {
        if (isDisabled()) return;
        if (keyCode == gg.essential.universal.UKeyboard.KEY_LEFT) step(-1);
        else if (keyCode == gg.essential.universal.UKeyboard.KEY_RIGHT) step(1);
    }

    @Override
    protected void onFrame() {
        super.onFrame();
        float w = Math.max(minWidth, label.getWidth() + 2f * 18f);
        // widest label wins so the control does not jump while cycling
        for (T item : items) w = Math.max(w, 2f * 18f + labelWidth(item));
        if (w != appliedWidth) {
            appliedWidth = w;
            getConstraints().setWidth(new PixelConstraint(w));
        }
    }

    private float labelWidth(T item) {
        return gg.essential.universal.UGraphics.getStringWidth(labeler.apply(item)) * theme().get(Tokens.FONT_SCALE);
    }

    @Override
    protected Color resolveFill(Theme t) {
        Color base = t.get(Tokens.SURFACE_VARIANT);
        if (isDisabled()) return Colors.mix(base, t.get(Tokens.BACKGROUND), 0.55f);
        return isHovering() ? Colors.mix(base, t.get(Tokens.TEXT), 0.08f) : base;
    }

    @Override
    protected Color resolveBorder(Theme t) {
        return isFocused() ? t.get(Tokens.BORDER_FOCUS) : t.get(Tokens.BORDER);
    }

    @Override
    protected void restyle(Theme t, boolean animate) {
        super.restyle(t, animate);
        label.refresh(animate);
        left.refresh(animate);
        right.refresh(animate);
        float h = t.get(Tokens.CONTROL_HEIGHT_MD);
        if (h != appliedHeight) {
            appliedHeight = h;
            getConstraints().setHeight(new PixelConstraint(h));
        }
    }
}
