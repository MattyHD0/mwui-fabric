package dev.mwtty.mwui.component.toggle;

import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.core.RoundedBox;
import dev.mwtty.mwui.core.Sizes;
import dev.mwtty.mwui.state.Observable;
import dev.mwtty.mwui.theme.Colors;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.constraints.CenterConstraint;
import gg.essential.elementa.constraints.PixelConstraint;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/** Row of mutually exclusive options in one pill-shaped track; the selected one is highlighted. */
public class SegmentedControl<T> extends RoundedBox {
    private final Observable<T> value;
    private final List<Segment> segments = new ArrayList<>();
    private float[] applied = new float[0];
    private float appliedHeight = Float.NaN;

    public SegmentedControl(List<T> items, T initial) { this(items, initial, String::valueOf); }

    public SegmentedControl(List<T> items, T initial, Function<T, String> labeler) {
        this.value = Observable.of(initial);
        radiusToken(Tokens.RADIUS_MD);
        fillToken(Tokens.SURFACE_VARIANT);
        for (T item : items) {
            Segment s = new Segment(item, labeler.apply(item));
            segments.add(s);
            content().addChild(s);
        }
        value.onChange(v -> segments.forEach(s -> s.refresh(true)));
    }

    public Observable<T> value() { return value; }

    @Override
    protected void restyle(Theme t, boolean animate) {
        super.restyle(t, animate);
        float h = t.get(Tokens.CONTROL_HEIGHT_MD) + 4f;
        if (h != appliedHeight) {
            appliedHeight = h;
            getConstraints().setHeight(new PixelConstraint(h));
        }
    }

    /** Segment widths follow their measured labels, so the track is sized here each frame. */
    @Override
    protected void onFrame() {
        super.onFrame();
        Theme t = theme();
        float pad = t.get(Tokens.SPACING_MD);
        float[] next = new float[segments.size()];
        float x = 2f;
        for (int i = 0; i < next.length; i++) {
            next[i] = segments.get(i).label.getWidth() + 2f * pad;
            x += next[i];
        }
        if (Arrays.equals(next, applied)) return;
        applied = next;
        float cursor = 2f;
        for (int i = 0; i < next.length; i++) {
            Segment s = segments.get(i);
            s.getConstraints().setX(new PixelConstraint(cursor));
            s.getConstraints().setWidth(new PixelConstraint(next[i]));
            cursor += next[i];
        }
        getConstraints().setWidth(new PixelConstraint(x + 2f + 2f * t.get(Tokens.BORDER_WIDTH)));
    }

    private final class Segment extends RoundedBox {
        final T item;
        final Label label;

        Segment(T item, String text) {
            this.item = item;
            setFocusable(true);
            radiusToken(Tokens.RADIUS_SM);
            hollowBorder(true); // the fill is see-through
            label = new Label(text).color(t -> selected() ? t.get(Tokens.ON_PRIMARY)
                : isHovering() ? t.get(Tokens.TEXT) : t.get(Tokens.TEXT_MUTED));
            label.getConstraints().setX(new CenterConstraint());
            label.getConstraints().setY(new CenterConstraint());
            content().addChild(label);
            getConstraints().setY(new PixelConstraint(2f));
            getConstraints().setHeight(Sizes.relativeMinus(4f));
        }

        private boolean selected() { return Objects.equals(value.get(), item); }

        @Override
        protected void clicked() { if (!isDisabled()) value.set(item); }

        @Override
        protected Color resolveFill(Theme t) {
            if (selected()) {
                Color p = t.get(Tokens.PRIMARY);
                return isHovering() ? Colors.mix(p, t.get(Tokens.TEXT), 0.12f) : p;
            }
            Color s = t.get(Tokens.SURFACE);
            return isHovering() ? s : Colors.transparent(s);
        }

        @Override
        protected Color resolveBorder(Theme t) {
            return isFocused() ? t.get(Tokens.BORDER_FOCUS) : Colors.transparent(resolveFill(t));
        }

        @Override
        protected void restyle(Theme t, boolean animate) {
            super.restyle(t, animate);
            label.refresh(animate);
        }
    }
}
