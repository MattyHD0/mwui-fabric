package dev.mwtty.mwui.component.input;

import dev.mwtty.mwui.core.RoundedBox;
import dev.mwtty.mwui.core.Sizes;
import dev.mwtty.mwui.core.TextStyle;
import dev.mwtty.mwui.state.Observable;
import dev.mwtty.mwui.core.Animator;
import dev.mwtty.mwui.theme.Colors;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.components.Window;
import gg.essential.elementa.components.input.UIMultilineTextInput;
import gg.essential.elementa.constraints.PixelConstraint;
import kotlin.Unit;

import java.awt.Color;
import java.util.function.Consumer;

/** Multi-line text field with a fixed number of visible rows; Enter (or Shift+Enter) inserts a new line. */
public class TextArea extends RoundedBox {
    private static final float PAD = 6f, LINE = 10f;
    private static final Color SELECTION = Colors.rgba(0x3B82F6, 0.4f);

    private final UIMultilineTextInput input;
    private final TextStyle textStyle;
    private final Observable<String> value = Observable.of("");
    private final int rows;
    private int maxLength = -1;
    private Consumer<String> onCommit = s -> {};
    private boolean syncing, pendingSync = true;
    private String lastGood = "";
    private float wrappedAt;

    public TextArea() { this(4); }

    public TextArea(int rows) {
        this.rows = Math.max(1, rows);
        setFocusable(true);
        input = new UIMultilineTextInput("", false, SELECTION, Color.WHITE, true, SELECTION, Color.WHITE, Colors.rgb(0x60A5FA));
        textStyle = new TextStyle(input);
        input.getConstraints().setX(new PixelConstraint(PAD));
        input.getConstraints().setY(new PixelConstraint(PAD));
        input.getConstraints().setWidth(Sizes.relativeMinus(2f * PAD));
        input.getConstraints().setHeight(new PixelConstraint(this.rows * LINE));
        input.setMaxHeight(new PixelConstraint(this.rows * LINE));
        InputClip.add(content(), input);
        getConstraints().setWidth(new PixelConstraint(240f)); // default; a width set later replaces it
        getConstraints().setHeight(new PixelConstraint(this.rows * LINE + 2f * PAD + 2f));

        input.onUpdate(text -> { onTyped(text); return Unit.INSTANCE; });
        // Elementa only inserts a new line on Shift+Enter; plain Enter fires onActivate, which we turn into a new line too
        input.onActivate(text -> { insertNewLine(); return Unit.INSTANCE; });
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
            if (!v.equals(input.getText())) pendingSync = true;
        });
    }

    public TextArea maxLength(int maxLength) { this.maxLength = maxLength; return this; }

    public TextArea onCommit(Consumer<String> listener) { this.onCommit = listener; return this; }

    public TextArea setText(String text) { value.set(text); return this; }

    public Observable<String> value() { return value; }

    public String getText() { return value.get(); }

    public UIMultilineTextInput input() { return input; }

    private void insertNewLine() {
        try {
            java.lang.reflect.Method m = gg.essential.elementa.components.input.AbstractTextInput.class
                .getDeclaredMethod("commitTextAddition", String.class);
            m.setAccessible(true);
            m.invoke(input, "\n");
            onTyped(input.getText());
        } catch (ReflectiveOperationException | RuntimeException e) {
            org.slf4j.LoggerFactory.getLogger("mwui").warn("TextArea could not insert a new line", e);
        }
    }

    private void onTyped(String text) {
        if (syncing) return;
        if (maxLength >= 0 && text.length() > maxLength) {
            setInputText(lastGood);
            return;
        }
        lastGood = text;
        value.set(text);
    }

    @Override
    protected void onFrame() {
        super.onFrame();
        // Elementa only wraps when the text is set, so with no width yet or an older one it would break in the wrong places
        float width = input.getWidth();
        if (width <= 0f || (!pendingSync && width == wrappedAt)) return;
        pendingSync = false;
        wrappedAt = width;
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
        if (isFocused()) return t.get(Tokens.BORDER_FOCUS);
        if (isDisabled()) return Colors.alpha(t.get(Tokens.BORDER), 0.5f);
        return isHovering() ? Colors.mix(t.get(Tokens.BORDER), t.get(Tokens.TEXT), 0.3f) : t.get(Tokens.BORDER);
    }

    @Override
    protected void restyle(Theme t, boolean animate) {
        super.restyle(t, animate);
        if (t.get(Tokens.FONT).provider() != input.getFontProvider()) pendingSync = true; // the lines wrap elsewhere
        textStyle.apply(t, 1f);
        Animator.color(input, isDisabled() ? t.get(Tokens.TEXT_DISABLED) : t.get(Tokens.TEXT), t, animate);
    }
}
