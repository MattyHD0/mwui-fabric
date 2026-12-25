package dev.mwtty.mwui.component.input;

import dev.mwtty.mwui.core.Sizes;
import dev.mwtty.mwui.component.button.Button;
import dev.mwtty.mwui.component.display.Icon;
import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.state.Observable;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.constraints.AdditiveConstraint;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;
import gg.essential.universal.UKeyboard;

import java.util.Locale;
import java.util.regex.Pattern;

/** Number field with -/+ buttons, mouse wheel and Up/Down keys. Typed values apply on Enter / focus loss and are clamped. */
public class NumberInput extends MWComponent {
    private static final float BUTTON_W = 20f, GAP = 4f;

    private final Observable<Double> value;
    private final double min, max, step;
    private final int decimals;
    private final Button dec = new Button("", Button.Variant.SECONDARY).icon(Icon.Glyph.MINUS);
    private final Button inc = new Button("", Button.Variant.SECONDARY).icon(Icon.Glyph.PLUS);
    private final TextInput field = new TextInput();
    private float appliedHeight = Float.NaN;

    public NumberInput(double min, double max, double initial, double step) {
        if (max <= min) throw new IllegalArgumentException("max must be > min");
        if (step <= 0) throw new IllegalArgumentException("step must be > 0");
        this.min = min;
        this.max = max;
        this.step = step;
        this.decimals = decimalsOf(step);
        this.value = Observable.of(normalize(initial));

        getConstraints().setWidth(new PixelConstraint(120f));
        getConstraints().setHeight(new PixelConstraint(20f));

        Pattern allowed = Pattern.compile("^" + (min < 0 ? "-?" : "") + "\\d*" + (decimals > 0 ? "(\\.\\d*)?" : "") + "$");
        field.filter(s -> allowed.matcher(s).matches());
        field.setText(format(value.get()));
        field.getConstraints().setX(new PixelConstraint(BUTTON_W + GAP));
        field.getConstraints().setWidth(Sizes.relativeMinus(2f * (BUTTON_W + GAP)));
        field.onCommit(this::commit);
        field.input().onKeyTypeConsumer((ch, keyCode) -> {
            if (keyCode == UKeyboard.KEY_UP) adjust(1);
            else if (keyCode == UKeyboard.KEY_DOWN) adjust(-1);
        });

        dec.focusable(false).width(new PixelConstraint(BUTTON_W)).onClick(() -> adjust(-1));
        dec.getConstraints().setX(new PixelConstraint(0f));
        inc.focusable(false).width(new PixelConstraint(BUTTON_W)).onClick(() -> adjust(1));
        inc.getConstraints().setX(new PixelConstraint(0f, true, false));

        addChild(dec);
        addChild(field);
        addChild(inc);

        onMouseScrollConsumer(e -> {
            if (!isDisabled() && e.getDelta() != 0) adjust(e.getDelta() > 0 ? 1 : -1);
        });
        value.onChange(v -> field.setText(format(v)));
    }

    public static NumberInput ofInt(int min, int max, int initial) { return new NumberInput(min, max, initial, 1); }

    public Observable<Double> value() { return value; }

    public double getValue() { return value.get(); }

    public NumberInput setValue(double v) {
        value.set(normalize(v));
        return this;
    }

    @Override
    public void setDisabled(boolean disabled) {
        super.setDisabled(disabled);
        dec.setDisabled(disabled);
        inc.setDisabled(disabled);
        field.setDisabled(disabled);
    }

    private void adjust(int direction) {
        if (isDisabled()) return;
        value.set(normalize(value.get() + direction * step));
    }

    private void commit(String text) {
        double parsed;
        try {
            parsed = Double.parseDouble(text);
        } catch (NumberFormatException e) {
            field.setText(format(value.get())); // "", "-" or "." : go back to the current value
            return;
        }
        value.set(normalize(parsed));
        field.setText(format(value.get())); // re-format even when the value did not change
    }

    private double normalize(double v) {
        double clamped = Math.max(min, Math.min(max, v));
        double scale = Math.pow(10, decimals);
        return Math.max(min, Math.min(max, Math.round(clamped * scale) / scale));
    }

    private String format(double v) {
        return decimals == 0 ? Long.toString(Math.round(v)) : String.format(Locale.ROOT, "%." + decimals + "f", v);
    }

    private static int decimalsOf(double step) {
        String s = java.math.BigDecimal.valueOf(step).stripTrailingZeros().toPlainString();
        int dot = s.indexOf('.');
        return dot < 0 ? 0 : s.length() - dot - 1;
    }

    @Override
    protected void restyle(Theme t, boolean animate) {
        float h = t.get(Tokens.CONTROL_HEIGHT_MD);
        if (h != appliedHeight) {
            appliedHeight = h;
            getConstraints().setHeight(new PixelConstraint(h));
        }
    }
}
