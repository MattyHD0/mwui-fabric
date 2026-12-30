package dev.mwtty.mwui.component.slider;

import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.core.RoundedBox;
import dev.mwtty.mwui.core.Sizes;
import dev.mwtty.mwui.state.Observable;
import dev.mwtty.mwui.state.Range;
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

/**
 * Slider with two thumbs selecting a {@link Range} inside [min, max]. A press grabs the nearest thumb;
 * the thumbs cannot cross. Arrow keys move the active thumb (Up/Down switch which one, Shift = x10).
 */
public class RangeSlider extends MWComponent {
    private static final float TRACK_H = 6f, THUMB = 14f, VALUE_GAP = 8f, AREA_H = THUMB + 4f;
    /** Line height of the numbers over the thumbs, before the font scale, and the space between two of them. */
    private static final float LINE_H = 10f, NUMBER_GAP = 4f;

    private final Observable<Range> value;
    private final double min, max, step;
    private final int decimals;

    private final UIContainer area = new UIContainer();
    private final RoundedBox track = new RoundedBox();
    private final RoundedBox fillBar = new RoundedBox();
    private final RoundedBox lowThumb = new RoundedBox();
    private final RoundedBox highThumb = new RoundedBox();
    private Label valueLabel;
    private Label lowNumber, highNumber;
    private DoubleFunction<String> formatter;
    private boolean dragging;
    private boolean activeHigh;
    /** Both thumbs overlap under the press: the drag direction decides which one moves. */
    private boolean undecided;
    private float pressX;
    private float lastWidth = Float.NaN;
    private Range lastValue;

    public RangeSlider(double min, double max, double low, double high, double step) {
        if (max <= min) throw new IllegalArgumentException("max must be > min");
        if (step <= 0) throw new IllegalArgumentException("step must be > 0");
        this.min = min;
        this.max = max;
        this.step = step;
        this.decimals = Math.max(0, java.math.BigDecimal.valueOf(step).stripTrailingZeros().scale());
        double lo = snap(Math.min(low, high)), hi = snap(Math.max(low, high));
        this.value = Observable.of(new Range(lo, hi));
        setFocusable(true);

        getConstraints().setWidth(new PixelConstraint(160f));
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

        fillBar.radiusToken(Tokens.RADIUS_FULL).fill(this::accent).border(this::accent);
        fillBar.getConstraints().setX(new PixelConstraint(0f));
        fillBar.getConstraints().setY(new PixelConstraint(0f));
        fillBar.getConstraints().setHeight(new RelativeConstraint(1f));
        fillBar.getConstraints().setWidth(new PixelConstraint(0f));
        track.content().addChild(fillBar);

        for (boolean high_ : new boolean[] {false, true}) {
            RoundedBox thumb = high_ ? highThumb : lowThumb;
            thumb.radiusToken(Tokens.RADIUS_FULL)
                .fill(t -> isDisabled() ? Colors.alpha(t.get(Tokens.ON_PRIMARY), 0.6f) : t.get(Tokens.ON_PRIMARY))
                .border(t -> isFocused() && activeHigh == high_ ? t.get(Tokens.BORDER_FOCUS)
                    : isDisabled() ? accent(t)
                    : (isHovering() || isPressed()) ? Colors.mix(t.get(Tokens.PRIMARY), t.get(Tokens.TEXT), 0.25f) : t.get(Tokens.PRIMARY));
            thumb.getConstraints().setX(new PixelConstraint(0f));
            thumb.getConstraints().setY(new CenterConstraint());
            thumb.getConstraints().setWidth(new PixelConstraint(THUMB));
            thumb.getConstraints().setHeight(new PixelConstraint(THUMB));
            area.addChild(thumb);
        }

        onMouseClickConsumer(e -> {
            if (isDisabled() || e.getMouseButton() != 0 || !area.isPointInside(e.getAbsoluteX(), e.getAbsoluteY())) return;
            dragging = true;
            double v = valueAt(e.getAbsoluteX());
            Range r = value.get();
            float travel = Math.max(1f, area.getWidth() - THUMB);
            float pxFromThumbs = (float) (Math.abs(v - r.low()) / (max - min)) * travel;
            if (r.low() == r.high() && pxFromThumbs <= THUMB) {
                undecided = true; // wait to see which way the mouse goes
                pressX = e.getAbsoluteX();
                return;
            }
            activeHigh = Math.abs(v - r.high()) < Math.abs(v - r.low()) || (v >= r.high());
            move(v);
        });
        onMouseReleaseRunnable(() -> { dragging = false; undecided = false; });
        for (UIComponent c : new UIComponent[] {this, area, track, fillBar, lowThumb, highThumb}) {
            c.onMouseDragConsumer((x, y, button) -> {
                if (!dragging || isDisabled()) return;
                float ax = c.getLeft() + x;
                if (undecided) {
                    if (Math.abs(ax - pressX) < 1f) return;
                    activeHigh = ax > pressX; // right drags the upper thumb, left the lower one
                    undecided = false;
                    refresh(true);
                }
                move(valueAt(ax));
            });
        }
        value.onChange(v -> {
            if (valueLabel != null) valueLabel.setText(format(v));
            refresh(false);
        });
    }

    public Observable<Range> value() { return value; }

    public RangeSlider setRange(double low, double high) {
        value.set(new Range(snap(Math.min(low, high)), snap(Math.max(low, high))));
        return this;
    }

    /** Shows the selected range to the right of the track. */
    public RangeSlider showValue() {
        if (valueLabel != null) return this;
        valueLabel = new Label(format(value.get())).color(t -> t.get(Tokens.TEXT_MUTED));
        valueLabel.getConstraints().setX(new PixelConstraint(0f, true, false));
        valueLabel.getConstraints().setY(new CenterConstraint());
        addChild(valueLabel);
        fitTrack(theme());
        if (lowNumber != null) fitHeight(theme());
        lastWidth = Float.NaN;
        return this;
    }

    /** Shows each number over its thumb. Makes the slider taller. Can be combined with {@link #showValue()}. */
    public RangeSlider showThumbValues() {
        if (lowNumber != null) return this;
        lowNumber = number();
        highNumber = number();
        area.getConstraints().setY(new PixelConstraint(0f, true, false));
        area.getConstraints().setHeight(new PixelConstraint(AREA_H));
        fitHeight(theme());
        lastWidth = Float.NaN;
        return this;
    }

    private Label number() {
        Label label = new Label("").color(t -> t.get(Tokens.TEXT_MUTED));
        label.getConstraints().setX(new PixelConstraint(0f));
        label.getConstraints().setY(new PixelConstraint(0f));
        addChild(label);
        return label;
    }

    /** Room for the numbers above the track; the value beside it stays level with the track. */
    private void fitHeight(Theme t) {
        float line = (float) Math.ceil(LINE_H * t.get(Tokens.FONT_SCALE));
        getConstraints().setHeight(new PixelConstraint(AREA_H + line));
        if (valueLabel != null) {
            valueLabel.getConstraints().setY(new PixelConstraint((AREA_H - line) / 2f, true, false));
        }
    }

    /** Centers each number over its thumb, inside the track, pushing them apart when they would overlap. */
    private void placeNumbers(Range r, float lowCenter, float highCenter, float width) {
        Theme t = theme();
        boolean same = r.low() == r.high();
        String low = format(r.low()), high = same ? "" : format(r.high());
        lowNumber.setText(low);
        highNumber.setText(high);
        float lowW = widthOf(low, t), highW = widthOf(high, t);
        float lowX = Math.max(0f, Math.min(width - lowW, lowCenter - lowW / 2f));
        float highX = Math.max(0f, Math.min(width - highW, highCenter - highW / 2f));
        if (!same && lowX + lowW + NUMBER_GAP > highX) {
            float total = lowW + NUMBER_GAP + highW;
            lowX = Math.max(0f, Math.min(width - total, (lowCenter + highCenter - total) / 2f));
            highX = lowX + lowW + NUMBER_GAP;
        }
        lowNumber.getConstraints().setX(new PixelConstraint(lowX));
        highNumber.getConstraints().setX(new PixelConstraint(highX));
    }

    private float widthOf(String text, Theme t) {
        return t.get(Tokens.FONT).width(text) * t.get(Tokens.FONT_SCALE);
    }

    /**
     * How each number is written, beside the track and over the thumbs, for example {@code v -> Math.round(v) + "%"}.
     * {@code null} restores the default.
     */
    public RangeSlider formatter(DoubleFunction<String> formatter) {
        this.formatter = formatter;
        if (valueLabel != null) {
            valueLabel.setText(format(value.get()));
            fitTrack(theme());
        }
        lastWidth = Float.NaN; // places the numbers over the thumbs again
        return this;
    }

    /** The track leaves room for the widest range, so that it keeps its size while dragging. */
    private void fitTrack(Theme t) {
        float room = (float) Math.ceil(2f * widestNumber(t) + widthOf(" - ", t));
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

    private String format(Range r) {
        return format(r.low()) + " - " + format(r.high());
    }

    private String format(double v) {
        if (formatter != null) return formatter.apply(v);
        return decimals == 0 ? Long.toString(Math.round(v)) : String.format(Locale.ROOT, "%." + decimals + "f", v);
    }

    private Color accent(Theme t) {
        Color c = t.get(Tokens.PRIMARY);
        return isDisabled() ? Colors.mix(c, t.get(Tokens.BACKGROUND), 0.55f) : c;
    }

    private double valueAt(float absoluteX) {
        float travel = area.getWidth() - THUMB;
        if (travel <= 0f) return min;
        double frac = Math.max(0.0, Math.min(1.0, (absoluteX - area.getLeft() - THUMB / 2f) / travel));
        return min + frac * (max - min);
    }

    /** Moves the active thumb to {@code v}, never past the other one. */
    private void move(double v) {
        Range r = value.get();
        double s = snap(v);
        value.set(activeHigh ? new Range(r.low(), Math.max(s, r.low())) : new Range(Math.min(s, r.high()), r.high()));
    }

    private double snap(double v) {
        double snapped = min + Math.round((v - min) / step) * step;
        snapped = Math.max(min, Math.min(max, snapped));
        double scale = Math.pow(10, decimals);
        return Math.round(snapped * scale) / scale;
    }

    /** Tab visits the lower thumb, then the upper one, then moves on (Shift+Tab goes the other way). */
    @Override
    protected boolean tabWithin(boolean backwards) {
        if (!backwards && !activeHigh) { activeHigh = true; refresh(true); return true; }
        if (backwards && activeHigh) { activeHigh = false; refresh(true); return true; }
        activeHigh = backwards; // next time the slider is entered from this direction it starts at the near end
        return false;
    }

    @Override
    protected void onKey(char ch, int keyCode) {
        double delta = UKeyboard.isShiftKeyDown() ? step * 10 : step;
        Range r = value.get();
        double cur = activeHigh ? r.high() : r.low();
        if (keyCode == UKeyboard.KEY_LEFT) move(cur - delta);
        else if (keyCode == UKeyboard.KEY_RIGHT) move(cur + delta);
        else if (keyCode == UKeyboard.KEY_UP || keyCode == UKeyboard.KEY_DOWN) { activeHigh = !activeHigh; refresh(true); }
    }

    @Override
    protected void restyle(Theme t, boolean animate) {
        track.refresh(animate);
        fillBar.refresh(animate);
        lowThumb.refresh(animate);
        highThumb.refresh(animate);
        if (valueLabel != null) {
            valueLabel.refresh(animate);
            fitTrack(t);
        }
        if (lowNumber != null) {
            lowNumber.refresh(animate);
            highNumber.refresh(animate);
            fitHeight(t);
            lastWidth = Float.NaN; // the font may have changed: place the numbers again
        }
    }

    @Override
    protected void onFrame() {
        float w = area.getWidth();
        Range r = value.get();
        if (w == lastWidth && r.equals(lastValue)) return;
        lastWidth = w;
        lastValue = r;
        float travel = Math.max(0f, w - THUMB);
        float lx = (float) ((r.low() - min) / (max - min)) * travel;
        float hx = (float) ((r.high() - min) / (max - min)) * travel;
        lowThumb.getConstraints().setX(new PixelConstraint(lx));
        highThumb.getConstraints().setX(new PixelConstraint(hx));
        fillBar.getConstraints().setX(new PixelConstraint(lx + THUMB / 2f));
        fillBar.getConstraints().setWidth(new PixelConstraint(hx - lx));
        if (lowNumber != null) placeNumbers(r, lx + THUMB / 2f, hx + THUMB / 2f, w);
    }
}
