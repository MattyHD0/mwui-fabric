package dev.mwtty.mwui.component.slider;

import dev.mwtty.mwui.core.Sizes;
import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.core.RoundedBox;
import dev.mwtty.mwui.state.Observable;
import dev.mwtty.mwui.theme.Colors;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.components.UIContainer;
import gg.essential.elementa.constraints.CenterConstraint;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;
import gg.essential.universal.UKeyboard;

import java.awt.Color;
import java.util.Locale;
import java.util.function.DoubleFunction;

/** Horizontal slider over [min, max] with a step. Drag, click the track, or use the arrow keys (Shift = x10). */
public class Slider extends MWComponent {
    private static final float TRACK_H = 6f, THUMB = 14f, VALUE_GAP = 8f;

    private final Observable<Double> value;
    private final double min, max, step;
    private final int decimals;

    private final UIContainer area = new UIContainer();
    private final RoundedBox track = new RoundedBox();
    private final RoundedBox fillBar = new RoundedBox();
    private final RoundedBox thumb = new RoundedBox();
    private Label valueLabel;
    private DoubleFunction<String> formatter;
    private boolean dragging;
    private float lastWidth = Float.NaN;
    private double lastValue = Double.NaN;

    public Slider(double min, double max, double initial, double step) {
        if (max <= min) throw new IllegalArgumentException("max must be > min");
        if (step <= 0) throw new IllegalArgumentException("step must be > 0");
        this.min = min;
        this.max = max;
        this.step = step;
        this.decimals = decimalsOf(step);
        this.value = Observable.of(snap(initial));
        setFocusable(true);

        getConstraints().setWidth(new PixelConstraint(120f));
        getConstraints().setHeight(new PixelConstraint(THUMB + 4f));

        area.getConstraints().setX(new PixelConstraint(0f));
        area.getConstraints().setY(new PixelConstraint(0f));
        area.getConstraints().setWidth(new RelativeConstraint(1f));
        area.getConstraints().setHeight(new RelativeConstraint(1f));
        addChild(area);

        track.radiusToken(Tokens.RADIUS_FULL)
            .fill(t -> t.get(Tokens.SURFACE_VARIANT))
            .border(t -> t.get(Tokens.BORDER));
        track.getConstraints().setX(new PixelConstraint(0f));
        track.getConstraints().setY(new CenterConstraint());
        track.getConstraints().setWidth(new RelativeConstraint(1f));
        track.getConstraints().setHeight(new PixelConstraint(TRACK_H));
        area.addChild(track);

        fillBar.radiusToken(Tokens.RADIUS_FULL)
            .fill(this::accent)
            .border(this::accent);
        fillBar.getConstraints().setX(new PixelConstraint(0f));
        fillBar.getConstraints().setY(new PixelConstraint(0f));
        fillBar.getConstraints().setHeight(new RelativeConstraint(1f));
        fillBar.getConstraints().setWidth(new PixelConstraint(0f));
        track.content().addChild(fillBar);

        thumb.radiusToken(Tokens.RADIUS_FULL)
            .fill(t -> isDisabled() ? Colors.alpha(t.get(Tokens.ON_PRIMARY), 0.6f) : t.get(Tokens.ON_PRIMARY))
            .border(t -> isFocused() ? t.get(Tokens.BORDER_FOCUS)
                : isDisabled() ? accent(t)
                : (isHovering() || isPressed()) ? Colors.mix(t.get(Tokens.PRIMARY), t.get(Tokens.TEXT), 0.25f) : t.get(Tokens.PRIMARY));
        thumb.getConstraints().setX(new PixelConstraint(0f));
        thumb.getConstraints().setY(new CenterConstraint());
        thumb.getConstraints().setWidth(new PixelConstraint(THUMB));
        thumb.getConstraints().setHeight(new PixelConstraint(THUMB));
        area.addChild(thumb);

        // Elementa delivers click and drag events to every component, wherever the mouse is, so we
        // only start a drag from a press that lands on the track (not on the value beside it) and end it on any release.
        onMouseClickConsumer(e -> {
            if (isDisabled() || e.getMouseButton() != 0 || !area.isPointInside(e.getAbsoluteX(), e.getAbsoluteY())) return;
            dragging = true;
            setFromAbsoluteX(e.getAbsoluteX());
        });
        onMouseReleaseRunnable(() -> dragging = false);
        // The drag may be delivered to whichever child was pressed, so listen on each of them.
        for (UIComponent c : new UIComponent[] {this, area, track, fillBar, thumb}) {
            c.onMouseDragConsumer((x, y, button) -> { if (dragging && !isDisabled()) setFromAbsoluteX(c.getLeft() + x); });
        }
        value.onChange(v -> { if (valueLabel != null) valueLabel.setText(format(v)); });
    }

    public static Slider ofInt(int min, int max, int initial) { return new Slider(min, max, initial, 1); }

    public Observable<Double> value() { return value; }

    public double getValue() { return value.get(); }

    /** Whether the player is holding it with the mouse. */
    public boolean isDragging() { return dragging; }

    public Slider setValue(double v) {
        value.set(snap(v));
        return this;
    }

    /** Shows the current value to the right of the track. */
    public Slider showValue() {
        if (valueLabel != null) return this;
        valueLabel = new Label(format(value.get())).color(t -> t.get(Tokens.TEXT_MUTED));
        valueLabel.getConstraints().setX(new PixelConstraint(0f, true, false));
        valueLabel.getConstraints().setY(new CenterConstraint());
        addChild(valueLabel);
        fitTrack(theme());
        return this;
    }

    /** How the shown value is written, for example {@code v -> Math.round(v) + "%"}. {@code null} restores the default. */
    public Slider formatter(DoubleFunction<String> formatter) {
        this.formatter = formatter;
        if (valueLabel != null) {
            valueLabel.setText(format(value.get()));
            fitTrack(theme());
        }
        return this;
    }

    /** The track leaves room for the widest value, so that it keeps its size while dragging. */
    private void fitTrack(Theme t) {
        float room = (float) Math.ceil(widestNumber(t));
        area.getConstraints().setWidth(Sizes.relativeMinus(room + VALUE_GAP));
    }

    /** Width of the widest number. A custom format can be wider between the ends, so short sliders try every step. */
    private float widestNumber(Theme t) {
        float widest = Math.max(digitsWidth(min, t), digitsWidth(max, t));
        long steps = (long) Math.ceil((max - min) / step);
        if (formatter != null && steps <= 1000) {
            for (long i = 1; i < steps; i++) widest = Math.max(widest, digitsWidth(snap(min + i * step), t));
        }
        return widest;
    }

    private float digitsWidth(double v, Theme t) {
        return t.get(Tokens.FONT).width(format(v).replaceAll("[0-9]", "0")) * t.get(Tokens.FONT_SCALE);
    }

    private Color accent(Theme t) {
        Color c = t.get(Tokens.PRIMARY);
        return isDisabled() ? Colors.mix(c, t.get(Tokens.BACKGROUND), 0.55f) : c;
    }

    private void setFromAbsoluteX(float absoluteX) {
        float travel = area.getWidth() - THUMB;
        if (travel <= 0f) return;
        double frac = Math.max(0.0, Math.min(1.0, (absoluteX - area.getLeft() - THUMB / 2f) / travel));
        value.set(snap(min + frac * (max - min)));
    }

    /** Rounds to the step grid, clamps to the range and strips floating point noise. */
    private double snap(double v) {
        double snapped = min + Math.round((v - min) / step) * step;
        snapped = Math.max(min, Math.min(max, snapped));
        double scale = Math.pow(10, decimals);
        return Math.round(snapped * scale) / scale;
    }

    private String format(double v) {
        if (formatter != null) return formatter.apply(v);
        return decimals == 0 ? Long.toString(Math.round(v)) : String.format(Locale.ROOT, "%." + decimals + "f", v);
    }

    private static int decimalsOf(double step) {
        String s = java.math.BigDecimal.valueOf(step).stripTrailingZeros().toPlainString();
        int dot = s.indexOf('.');
        return dot < 0 ? 0 : s.length() - dot - 1;
    }

    @Override
    protected void onKey(char ch, int keyCode) {
        double delta = UKeyboard.isShiftKeyDown() ? step * 10 : step;
        if (keyCode == UKeyboard.KEY_LEFT || keyCode == UKeyboard.KEY_DOWN) value.set(snap(value.get() - delta));
        else if (keyCode == UKeyboard.KEY_RIGHT || keyCode == UKeyboard.KEY_UP) value.set(snap(value.get() + delta));
    }

    @Override
    protected void restyle(Theme t, boolean animate) {
        track.refresh(animate);
        fillBar.refresh(animate);
        thumb.refresh(animate);
        if (valueLabel != null) {
            valueLabel.refresh(animate);
            fitTrack(t);
        }
    }

    @Override
    protected void onFrame() {
        float w = area.getWidth();
        double v = value.get();
        if (w == lastWidth && v == lastValue) return;
        lastWidth = w;
        lastValue = v;
        float travel = Math.max(0f, w - THUMB);
        float x = (float) ((v - min) / (max - min)) * travel;
        thumb.getConstraints().setX(new PixelConstraint(x));
        fillBar.getConstraints().setWidth(new PixelConstraint(x + THUMB / 2f));
    }
}
