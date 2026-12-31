package dev.mwtty.mwui.component.input;

import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.core.RoundedBox;
import dev.mwtty.mwui.state.Keybind;
import dev.mwtty.mwui.state.Observable;
import dev.mwtty.mwui.theme.Colors;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.constraints.CenterConstraint;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.universal.UKeyboard;

import java.awt.Color;

/**
 * Click (or Enter), then press a key combination or a mouse button (middle or side) to bind it. Ctrl, Shift and Alt
 * are bound by themselves when they are released without another key.
 * Esc or Backspace/Delete unbinds. Clicking elsewhere cancels too.
 */
public class KeybindInput extends RoundedBox {
    private final Observable<Keybind> value;
    private final Label label;
    private boolean listening;
    private boolean ignoreNextKey;
    private boolean suppressClick;
    /** The Ctrl, Shift or Alt pressed last while listening: it is bound if released before any other key. */
    private int pendingModifier = UKeyboard.KEY_NONE;
    private float appliedHeight = Float.NaN;

    public KeybindInput(Keybind initial) {
        this.value = Observable.of(initial);
        setFocusable(true);
        getConstraints().setWidth(new PixelConstraint(140f));

        label = new Label(initial.displayName()).color(t ->
            listening ? t.get(Tokens.PRIMARY) : value.get().isBound() ? t.get(Tokens.TEXT) : t.get(Tokens.TEXT_MUTED));
        label.getConstraints().setX(new CenterConstraint());
        label.getConstraints().setY(new CenterConstraint());
        content().addChild(label);

        value.onChange(k -> { label.setText(k.displayName()); refresh(true); });

        onKeyTypeConsumer((ch, keyCode) -> {
            if (!listening) return;
            if (ignoreNextKey) { ignoreNextKey = false; return; } // the Enter/Space that started listening
            if (keyCode == UKeyboard.KEY_ESCAPE) { bind(Keybind.NONE); return; } // Esc leaves the key unbound
            if (keyCode == UKeyboard.KEY_BACKSPACE || keyCode == UKeyboard.KEY_DELETE) { bind(Keybind.NONE); return; }
            if (Keybind.isModifier(keyCode)) { pendingModifier = keyCode; return; } // wait for the key that may go with it
            bind(Keybind.key(keyCode, UKeyboard.isCtrlKeyDown(), UKeyboard.isShiftKeyDown(), UKeyboard.isAltKeyDown()));
        });
        onMouseClickConsumer(e -> {
            if (!listening) return;
            boolean inside = isPointInside(e.getAbsoluteX(), e.getAbsoluteY());
            if (e.getMouseButton() >= 2) {
                suppressClick = inside;
                bind(Keybind.mouse(e.getMouseButton(), UKeyboard.isCtrlKeyDown(), UKeyboard.isShiftKeyDown(), UKeyboard.isAltKeyDown()));
            } else if (!inside) {
                stop();
            }
        });
    }

    public Observable<Keybind> value() { return value; }

    public boolean isListening() { return listening; }

    @Override
    public void keyReleased(int keyCode) {
        if (!listening || keyCode != pendingModifier) return;
        // the released key is not one of its own modifiers, even if the other Ctrl, Shift or Alt is still down
        bind(Keybind.key(keyCode, UKeyboard.isCtrlKeyDown() && !Keybind.isCtrl(keyCode),
            UKeyboard.isShiftKeyDown() && !Keybind.isShift(keyCode), UKeyboard.isAltKeyDown() && !Keybind.isAlt(keyCode)));
    }

    /** Ends the capture first, so a failure while applying the value can never leave it stuck on "Press a key...". */
    private void bind(Keybind next) {
        listening = false;
        try {
            value.set(next);
        } finally {
            stop();
        }
    }

    @Override
    protected void onFrame() {
        super.onFrame();
        ignoreNextKey = false; // only ever meant for the key event of the Enter/Space that started the capture
        if (listening && !isFocused()) stop(); // a click elsewhere moved focus away
    }

    private void start() {
        listening = true;
        pendingModifier = UKeyboard.KEY_NONE;
        label.setText("Press a key...");
        refresh(true);
    }

    private void stop() {
        listening = false;
        label.setText(value.get().displayName());
        refresh(true);
    }

    @Override
    protected void clicked() {
        if (isDisabled()) return;
        if (suppressClick) { suppressClick = false; return; }
        if (listening) stop(); else start();
    }

    @Override
    protected void activate() {
        if (listening) return; // Enter/Space are handled as the new binding
        ignoreNextKey = true;
        start();
    }

    /** While listening, Tab is a key to bind and must not move the focus. */
    @Override
    protected boolean tabWithin(boolean backwards) { return listening; }

    @Override
    protected boolean escape() { return listening; }

    @Override
    public boolean capturesEscape() { return listening; }

    @Override
    protected Color resolveFill(Theme t) {
        return isDisabled() ? t.get(Tokens.SURFACE_VARIANT) : t.get(Tokens.SURFACE);
    }

    @Override
    protected Color resolveBorder(Theme t) {
        if (listening || isFocused()) return t.get(listening ? Tokens.PRIMARY : Tokens.BORDER_FOCUS);
        if (isDisabled()) return Colors.alpha(t.get(Tokens.BORDER), 0.5f);
        return isHovering() ? Colors.mix(t.get(Tokens.BORDER), t.get(Tokens.TEXT), 0.3f) : t.get(Tokens.BORDER);
    }

    @Override
    protected void restyle(Theme t, boolean animate) {
        super.restyle(t, animate);
        label.refresh(animate);
        float h = t.get(Tokens.CONTROL_HEIGHT_MD);
        if (h != appliedHeight) {
            appliedHeight = h;
            getConstraints().setHeight(new PixelConstraint(h));
        }
    }
}
