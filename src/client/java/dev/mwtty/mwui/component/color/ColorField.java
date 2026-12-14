package dev.mwtty.mwui.component.color;

import dev.mwtty.mwui.core.GradientView;
import dev.mwtty.mwui.core.RoundedBox;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;
import gg.essential.universal.UKeyboard;

import java.awt.Color;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * A gradient you drag a marker over: a hue or alpha strip (horizontal, fraction x) or the saturation/value
 * square (fractions x and y, both in 0..1). Building block of {@link ColorPicker}.
 */
public class ColorField extends RoundedBox {
    private final GradientView view;
    private final RoundedBox marker = new RoundedBox();
    private final boolean twoD;
    private BiConsumer<Float, Float> onChange = (x, y) -> {};
    private Supplier<Color> markerColor = () -> Color.WHITE;
    private float fx, fy;
    private boolean dragging;
    private float lastW = Float.NaN, lastH = Float.NaN, lastFx = Float.NaN, lastFy = Float.NaN;

    public ColorField(GradientView.Kind kind, float height) {
        this.twoD = kind == GradientView.Kind.SATURATION_VALUE;
        setFocusable(true);
        radiusToken(Tokens.RADIUS_SM);
        getConstraints().setWidth(new RelativeConstraint(1f));
        getConstraints().setHeight(new PixelConstraint(height));

        view = new GradientView(kind);
        view.getConstraints().setX(new PixelConstraint(0f));
        view.getConstraints().setY(new PixelConstraint(0f));
        view.getConstraints().setWidth(new RelativeConstraint(1f));
        view.getConstraints().setHeight(new RelativeConstraint(1f));
        content().addChild(view);

        marker.radiusToken(twoD ? Tokens.RADIUS_FULL : Tokens.RADIUS_SM)
            .fill(t -> markerColor.get())
            .border(t -> Color.WHITE);
        marker.getConstraints().setWidth(new PixelConstraint(twoD ? 10f : 6f));
        marker.getConstraints().setHeight(new PixelConstraint(twoD ? 10f : height + 2f));
        content().addChild(marker);

        // Elementa delivers press and drag events to every component, so only drags that started here count.
        onMouseClickConsumer(e -> {
            if (isDisabled() || e.getMouseButton() != 0 || !isPointInside(e.getAbsoluteX(), e.getAbsoluteY())) return;
            dragging = true;
            moveTo(e.getAbsoluteX(), e.getAbsoluteY());
        });
        onMouseReleaseRunnable(() -> dragging = false);
        for (UIComponent c : new UIComponent[] {this, content(), view, marker}) {
            c.onMouseDragConsumer((x, y, button) -> {
                if (dragging && !isDisabled()) moveTo(c.getLeft() + x, c.getTop() + y);
            });
        }
    }

    public ColorField base(Supplier<Color> base) { view.base(base); return this; }

    public ColorField markerColor(Supplier<Color> color) { this.markerColor = color; return this; }

    /** Called with (x, y) fractions whenever the user moves the marker. y is always 0 for strips. */
    public ColorField onChange(BiConsumer<Float, Float> listener) { this.onChange = listener; return this; }

    /** Moves the marker without notifying the listener. */
    public ColorField setPosition(float x, float y) {
        fx = clamp(x);
        fy = clamp(y);
        return this;
    }

    private static float clamp(float v) { return Math.max(0f, Math.min(1f, v)); }

    private void moveTo(float absoluteX, float absoluteY) {
        float w = view.getWidth(), h = view.getHeight();
        if (w <= 0f || h <= 0f) return;
        fx = clamp((absoluteX - view.getLeft()) / w);
        fy = twoD ? clamp((absoluteY - view.getTop()) / h) : 0f;
        onChange.accept(fx, fy);
    }

    @Override
    protected void onKey(char ch, int keyCode) {
        float d = UKeyboard.isShiftKeyDown() ? 0.1f : 0.01f;
        float nx = fx, ny = fy;
        if (keyCode == UKeyboard.KEY_LEFT) nx -= d;
        else if (keyCode == UKeyboard.KEY_RIGHT) nx += d;
        else if (twoD && keyCode == UKeyboard.KEY_UP) ny -= d;
        else if (twoD && keyCode == UKeyboard.KEY_DOWN) ny += d;
        else return;
        fx = clamp(nx);
        fy = clamp(ny);
        onChange.accept(fx, fy);
    }

    @Override
    protected Color resolveBorder(Theme t) {
        return isFocused() ? t.get(Tokens.BORDER_FOCUS) : t.get(Tokens.BORDER);
    }

    @Override
    protected void restyle(Theme t, boolean animate) {
        super.restyle(t, animate);
        marker.refresh(false); // follows the cursor: a colour fade would lag behind it
    }

    @Override
    protected void onFrame() {
        super.onFrame();
        float w = view.getWidth(), h = view.getHeight();
        if (w == lastW && h == lastH && fx == lastFx && fy == lastFy) return;
        boolean colorMayChange = fx != lastFx || fy != lastFy;
        lastW = w; lastH = h; lastFx = fx; lastFy = fy;
        float mw = marker.getWidth(), mh = marker.getHeight();
        marker.getConstraints().setX(new PixelConstraint(fx * w - mw / 2f));
        marker.getConstraints().setY(new PixelConstraint(twoD ? fy * h - mh / 2f : (h - mh) / 2f));
        if (colorMayChange) marker.refresh(false);
    }

    /** Re-reads the marker colour (call after the colour this field shows has changed). */
    public void markerChanged() { marker.refresh(false); }
}
