package dev.mwtty.mwui.component.color;

import dev.mwtty.mwui.component.input.TextInput;
import dev.mwtty.mwui.component.layout.Stack;
import dev.mwtty.mwui.core.GradientView;
import dev.mwtty.mwui.core.RoundedBox;
import dev.mwtty.mwui.state.Observable;
import dev.mwtty.mwui.theme.Colors;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.constraints.PixelConstraint;

import java.awt.Color;
import java.util.List;
import java.util.Locale;

/**
 * Saturation/value square, hue strip, optional alpha strip, hex field and a row of presets, all bound to
 * one {@code Observable<Color>}. Hue is remembered while the colour is grey or black, so dragging to the
 * corner of the square does not lose it.
 */
public class ColorPicker extends Stack {
    public static final float WIDTH = 176f;
    private static final List<Integer> PRESETS = List.of(
        0xEF4444, 0xF59E0B, 0xEAB308, 0x22C55E, 0x06B6D4, 0x3B82F6, 0x8B5CF6, 0xEC4899, 0xFFFFFF, 0x000000);

    private final Observable<Color> value;
    private final boolean withAlpha;
    private final ColorField sv, hue, alphaField;
    private final TextInput hex;
    private final RoundedBox preview = new RoundedBox();
    private float h, s, v;
    private int a;
    private boolean internal;

    public ColorPicker(Color initial) { this(initial, true); }

    public ColorPicker(Color initial, boolean withAlpha) {
        super(Direction.VERTICAL);
        gap(8f);
        this.withAlpha = withAlpha;
        this.value = Observable.of(initial);
        getConstraints().setWidth(new PixelConstraint(WIDTH));
        read(initial);

        sv = new ColorField(GradientView.Kind.SATURATION_VALUE, 100f)
            .base(() -> Color.getHSBColor(h, 1f, 1f))
            .markerColor(this::opaque)
            .onChange((x, y) -> { s = x; v = 1f - y; push(); });
        hue = new ColorField(GradientView.Kind.HUE, 14f)
            .markerColor(() -> Color.getHSBColor(h, 1f, 1f))
            .onChange((x, y) -> { h = Math.min(x, 0.9999f); push(); });
        alphaField = withAlpha
            ? new ColorField(GradientView.Kind.ALPHA, 14f)
                .base(this::opaque)
                .markerColor(this::opaque)
                .onChange((x, y) -> { a = Math.round(x * 255f); push(); })
            : null;

        preview.radiusToken(Tokens.RADIUS_SM)
            .fill(t -> value.get())
            .border(t -> t.get(Tokens.BORDER));
        preview.getConstraints().setWidth(new PixelConstraint(20f));
        preview.getConstraints().setHeight(new PixelConstraint(20f));

        hex = new TextInput("#RRGGBB").maxLength(withAlpha ? 9 : 7)
            .filter(t -> t.matches("#?[0-9a-fA-F]*"));
        hex.getConstraints().setWidth(new PixelConstraint(WIDTH - 28f));
        hex.value().onChange(this::onHexTyped);

        Stack presets = Stack.horizontal().gap(4f);
        for (int rgb : PRESETS) presets.add(new Preset(Colors.rgb(rgb)));

        add(sv, hue);
        if (alphaField != null) add(alphaField);
        add(row(preview, hex), presets);
        sync();

        value.onChange(c -> {
            if (!internal) read(c);
            sync();
        });
    }

    public Observable<Color> value() { return value; }

    public Color getColor() { return value.get(); }

    public ColorPicker select(Color c) {
        value.set(c);
        return this;
    }

    private static Stack row(RoundedBox first, TextInput second) {
        Stack r = Stack.horizontal().gap(8f);
        r.add(first, second);
        return r;
    }

    private Color opaque() { return Color.getHSBColor(h, s, v); }

    private void read(Color c) {
        float[] hsb = Color.RGBtoHSB(c.getRed(), c.getGreen(), c.getBlue(), null);
        if (hsb[1] > 0f && hsb[2] > 0f) h = hsb[0];
        s = hsb[1];
        v = hsb[2];
        a = withAlpha ? c.getAlpha() : 255;
    }

    /** The user moved a field: rebuild the colour from h/s/v/a. */
    private void push() {
        Color rgb = Color.getHSBColor(h, s, v);
        internal = true;
        try {
            value.set(new Color(rgb.getRed(), rgb.getGreen(), rgb.getBlue(), a));
        } finally {
            internal = false;
        }
        sync(); // the colour may have been identical, in which case the listener did not run
    }

    /** Moves markers and the hex text to match h/s/v/a. */
    private void sync() {
        sv.setPosition(s, 1f - v);
        hue.setPosition(h, 0f);
        if (alphaField != null) alphaField.setPosition(a / 255f, 0f);
        sv.markerChanged();
        hue.markerChanged();
        if (alphaField != null) alphaField.markerChanged();
        preview.refresh(false);
        String text = hexOf(value.get());
        if (!text.equalsIgnoreCase(hex.getText().startsWith("#") ? hex.getText() : "#" + hex.getText())) hex.setText(text);
    }

    private String hexOf(Color c) {
        String rgb = String.format(Locale.ROOT, "#%02X%02X%02X", c.getRed(), c.getGreen(), c.getBlue());
        return withAlpha && c.getAlpha() != 255 ? rgb + String.format(Locale.ROOT, "%02X", c.getAlpha()) : rgb;
    }

    private void onHexTyped(String text) {
        String digits = text.startsWith("#") ? text.substring(1) : text;
        if (digits.length() != 6 && !(withAlpha && digits.length() == 8)) return;
        int rgb = Integer.parseInt(digits.substring(0, 6), 16);
        int alpha = digits.length() == 8 ? Integer.parseInt(digits.substring(6), 16) : 255;
        value.set(new Color((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, alpha));
    }

    private final class Preset extends RoundedBox {
        private final Color color;

        Preset(Color color) {
            this.color = color;
            setFocusable(true);
            radiusToken(Tokens.RADIUS_SM);
            getConstraints().setWidth(new PixelConstraint(14f));
            getConstraints().setHeight(new PixelConstraint(14f));
        }

        @Override
        protected void clicked() {
            value.set(new Color(color.getRed(), color.getGreen(), color.getBlue(), a));
        }

        @Override
        protected Color resolveFill(Theme t) { return color; }

        @Override
        protected Color resolveBorder(Theme t) {
            return isFocused() ? t.get(Tokens.BORDER_FOCUS)
                : isHovering() ? t.get(Tokens.TEXT) : t.get(Tokens.BORDER);
        }
    }
}
