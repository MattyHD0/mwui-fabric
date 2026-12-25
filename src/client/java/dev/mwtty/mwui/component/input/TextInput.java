package dev.mwtty.mwui.component.input;

import dev.mwtty.mwui.core.Sizes;
import dev.mwtty.mwui.core.Animator;
import dev.mwtty.mwui.core.RoundedBox;
import dev.mwtty.mwui.core.TextStyle;
import dev.mwtty.mwui.state.Observable;
import dev.mwtty.mwui.theme.Colors;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.components.Window;
import gg.essential.elementa.components.input.UIPasswordInput;
import gg.essential.elementa.components.input.UITextInput;
import gg.essential.elementa.constraints.CenterConstraint;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;
import kotlin.Unit;

import java.awt.Color;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Single-line text field with placeholder, input filter, max length and validation. The value updates
 * on every keystroke; {@link #onCommit} fires on Enter or when focus is lost.
 */
public class TextInput extends RoundedBox {
    private static final float PAD = 6f;
    private static final Color SELECTION = Colors.rgba(0x3B82F6, 0.4f);

    private final UITextInput input;
    private final TextStyle textStyle;
    private final Observable<String> value = Observable.of("");
    private Predicate<String> filter;
    private int maxLength = -1;
    private Function<String, String> validator;
    private String error;
    private Consumer<String> onCommit = s -> {};
    private boolean syncing;
    private boolean pendingSync = true;
    private String lastGood = "";
    private float appliedHeight = Float.NaN;
    private dev.mwtty.mwui.component.display.Icon leading;
    private dev.mwtty.mwui.component.display.Label prefixLabel, suffixLabel;
    private float leftInset = PAD, rightInset = PAD;

    public TextInput() { this(""); }

    public TextInput(String placeholder) { this(placeholder, false); }

    /** A field that shows its text as asterisks (the value itself is the real text). */
    public static TextInput password(String placeholder) { return new TextInput(placeholder, true); }

    private TextInput(String placeholder, boolean password) {
        setFocusable(true);
        getConstraints().setWidth(new PixelConstraint(160f)); // default; a width set later replaces it
        input = password
            ? new UIPasswordInput('*', placeholder, false, SELECTION, Color.WHITE, true, SELECTION, Color.WHITE, Colors.rgb(0x60A5FA))
            : new UITextInput(placeholder, false, SELECTION, Color.WHITE, true, SELECTION, Color.WHITE, Colors.rgb(0x60A5FA));
        textStyle = new TextStyle(input);
        input.getConstraints().setX(new PixelConstraint(PAD));
        input.getConstraints().setY(new CenterConstraint());
        input.getConstraints().setWidth(Sizes.relativeMinus(2f * PAD));
        input.getConstraints().setHeight(new PixelConstraint(9f));
        InputClip.add(content(), input);

        input.onUpdate(text -> { onTyped(text); return Unit.INSTANCE; });
        input.onActivate(text -> { onCommit.accept(value.get()); return Unit.INSTANCE; });
        input.onFocus(c -> {
            if (isDisabled()) input.releaseWindowFocus();
            return Unit.INSTANCE;
        });
        input.onFocusLost(c -> {
            onCommit.accept(value.get());
            notifyFocusLost();
            return Unit.INSTANCE;
        });
        input.onKeyTypeConsumer((ch, keyCode) -> handleNavigationKey(keyCode));
        value.onChange(v -> {
            if (v.equals(input.getText())) return;
            pendingSync = true; // applied on the next frame: Elementa drops setText on a component that is not in a Window yet
            validate();
        });
    }

    // ---- configuration ----

    /** Rejects edits for which the predicate is false (the previous text is restored). */
    public TextInput filter(Predicate<String> filter) { this.filter = filter; return this; }

    public TextInput maxLength(int maxLength) { this.maxLength = maxLength; return this; }

    /** Returns an error message for invalid text, or null when it is valid. */
    public TextInput validator(Function<String, String> validator) {
        this.validator = validator;
        validate();
        return this;
    }

    /** Small glyph at the left edge of the field (e.g. a magnifier for a search box). */
    public TextInput icon(dev.mwtty.mwui.component.display.Icon.Glyph glyph) {
        if (leading == null) {
            leading = new dev.mwtty.mwui.component.display.Icon(glyph, 10f).color(Tokens.TEXT_MUTED);
            leading.getConstraints().setX(new PixelConstraint(PAD));
            leading.besideText();
            content().addChild(leading);
        } else {
            leading.glyph(glyph);
        }
        updateInsets();
        return this;
    }

    /** Muted text before the typed text (for example "https://"). */
    public TextInput prefix(String text) {
        if (prefixLabel == null) {
            prefixLabel = dev.mwtty.mwui.component.display.Label.muted(text);
            prefixLabel.getConstraints().setY(new CenterConstraint());
            content().addChild(prefixLabel);
        } else {
            prefixLabel.setText(text);
        }
        updateInsets();
        return this;
    }

    /** Muted text after the field, at its right edge (for example a unit like "px"). */
    public TextInput suffix(String text) {
        if (suffixLabel == null) {
            suffixLabel = dev.mwtty.mwui.component.display.Label.muted(text);
            suffixLabel.getConstraints().setX(new PixelConstraint(PAD, true, false));
            suffixLabel.getConstraints().setY(new CenterConstraint());
            content().addChild(suffixLabel);
        } else {
            suffixLabel.setText(text);
        }
        updateInsets();
        return this;
    }

    private float insetApplied = Float.NaN, insetRightApplied = Float.NaN;

    /** Places the inner input between the decorations; label widths are only known after layout, so this also runs per frame. */
    private void updateInsets() {
        float left = PAD, right = PAD;
        if (leading != null) left += leading.getWidth() + 4f;
        if (prefixLabel != null) {
            prefixLabel.getConstraints().setX(new PixelConstraint(left));
            left += prefixLabel.getWidth() + 2f;
        }
        if (suffixLabel != null) right += suffixLabel.getWidth() + 4f;
        if (left == insetApplied && right == insetRightApplied) return;
        insetApplied = left;
        insetRightApplied = right;
        input.getConstraints().setX(new PixelConstraint(left));
        input.getConstraints().setWidth(Sizes.relativeMinus(left + right));
    }

    public TextInput onCommit(Consumer<String> listener) { this.onCommit = listener; return this; }

    public TextInput setText(String text) {
        value.set(text);
        return this;
    }

    // ---- access ----

    public Observable<String> value() { return value; }

    public String getText() { return value.get(); }

    public String getError() { return error; }

    public TextInput setError(String error) {
        this.error = error;
        refresh(true);
        return this;
    }

    /** The underlying Elementa input, for advanced tweaks. */
    public UITextInput input() { return input; }

    // ---- internals ----

    private void onTyped(String text) {
        if (syncing) return;
        boolean tooLong = maxLength >= 0 && text.length() > maxLength;
        boolean rejected = filter != null && !text.isEmpty() && !filter.test(text);
        if (tooLong || rejected) {
            setInputText(lastGood);
            return;
        }
        lastGood = text;
        value.set(text);
        validate();
    }

    @Override
    protected void onFrame() {
        super.onFrame();
        if (leading != null || prefixLabel != null || suffixLabel != null) updateInsets();
        if (!pendingSync) return;
        pendingSync = false;
        setInputText(value.get());
    }

    private void setInputText(String text) {
        syncing = true;
        try {
            input.setText(text);
        } finally {
            syncing = false;
        }
        lastGood = text;
    }

    private void validate() {
        String next = validator != null ? validator.apply(value.get()) : null;
        if (java.util.Objects.equals(next, error)) return;
        error = next;
        refresh(true);
    }

    @Override
    protected UIComponent focusTarget() { return input; }

    @Override
    public void setDisabled(boolean disabled) {
        super.setDisabled(disabled);
        if (disabled && Window.Companion.ofOrNull(input) != null && input.hasFocus()) input.releaseWindowFocus();
    }

    @Override
    protected Color resolveFill(Theme t) {
        return isDisabled() ? t.get(Tokens.SURFACE_VARIANT) : t.get(Tokens.SURFACE);
    }

    @Override
    protected Color resolveBorder(Theme t) {
        if (error != null) return t.get(Tokens.DANGER);
        if (isFocused()) return t.get(Tokens.BORDER_FOCUS);
        if (isDisabled()) return Colors.alpha(t.get(Tokens.BORDER), 0.5f);
        return isHovering() ? Colors.mix(t.get(Tokens.BORDER), t.get(Tokens.TEXT), 0.3f) : t.get(Tokens.BORDER);
    }

    @Override
    protected void restyle(Theme t, boolean animate) {
        super.restyle(t, animate);
        textStyle.apply(t, 1f);
        if (leading != null) leading.refresh(animate);
        if (prefixLabel != null) prefixLabel.refresh(animate);
        if (suffixLabel != null) suffixLabel.refresh(animate);
        Animator.color(input, isDisabled() ? t.get(Tokens.TEXT_DISABLED) : t.get(Tokens.TEXT), t, animate);
        float h = t.get(Tokens.CONTROL_HEIGHT_MD);
        if (h != appliedHeight) {
            appliedHeight = h;
            getConstraints().setHeight(new PixelConstraint(h));
        }
    }
}
