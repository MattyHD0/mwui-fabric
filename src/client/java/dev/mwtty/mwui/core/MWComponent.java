package dev.mwtty.mwui.core;

import dev.mwtty.mwui.component.feedback.Tooltip;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.ThemeSource;
import gg.essential.elementa.UIComponent;
import gg.essential.universal.UKeyboard;
import gg.essential.universal.UMatrixStack;
import kotlin.Unit;

import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/**
 * Base of every MWUI component. Resolves the theme from the nearest {@link ThemeRoot}/{@link ThemeOverride}
 * above it (lazily, on first draw, and again whenever it is moved), keeps hover/pressed/focus/disabled
 * state, and calls {@link #restyle} whenever any of those or the theme changes.
 *
 * <p>Build structure in the constructor, apply theme-dependent colors in {@link #restyle}. Do not call
 * {@link #theme()} from a constructor: the component has no parent yet.
 */
public abstract class MWComponent extends UIComponent {
    private final Consumer<Theme> themeListener = t -> applyTheme(t, true);
    private ThemeSource source;
    private Runnable unsubscribe = () -> {};
    private Theme resolved;
    private UnaryOperator<Theme> style;

    private String tooltipText;
    private Tooltip tooltipView;
    private long hoverSince;
    private boolean hovering, pressed, focused, disabled, focusable;

    protected MWComponent() {
        // Once per frame for every component in the window, even ones Elementa skips drawing (a component that is
        // still 0x0 is culled, so hooking extract/draw would leave it 0x0 forever). animationFrame() would do
        // that too, but it runs about 240 times a second: several times per frame, and more the slower it gets.
        addUpdateFunc((dt, dtMs) -> { frame(); return Unit.INSTANCE; });
        onMouseEnterRunnable(() -> { hovering = true; hoverSince = System.nanoTime(); stateChanged(); });
        onMouseLeaveRunnable(() -> { hovering = false; pressed = false; stateChanged(); });
        onMouseClickConsumer(e -> {
            if (disabled || !isPointInside(e.getAbsoluteX(), e.getAbsoluteY())) return;
            pressed = true;
            if (focusable) requestFocus();
            stateChanged();
        });
        onMouseReleaseRunnable(() -> {
            if (!pressed) return;
            boolean click = hovering && !disabled;
            pressed = false;
            stateChanged();
            if (click) clicked();
        });
        onKeyTypeConsumer(this::handleKey);
        onFocusLost(c -> {
            FocusManager fm = ThemeResolver.findFocusManager(this);
            if (fm != null) fm.lostFocus(this);
            return Unit.INSTANCE;
        });
    }

    // ---- theme ----

    /** The theme in effect for this component (inherited, then patched by {@link #style}). */
    public final Theme theme() {
        bind();
        return resolved;
    }

    /**
     * Per-instance override, for one-off exceptions without a {@link ThemeOverride}. Affects this
     * component only; its children keep inheriting the tree's theme.
     */
    public final <C extends MWComponent> C style(UnaryOperator<Theme> change) {
        this.style = change;
        if (resolved != null && source != null) applyTheme(source.getEffectiveTheme(), true);
        @SuppressWarnings("unchecked") C self = (C) this;
        return self;
    }

    /** Apply theme- and state-dependent visuals. {@code animate} is false for the initial styling. */
    protected void restyle(Theme theme, boolean animate) {}

    private void bind() {
        ThemeSource s = ThemeResolver.findSource(this);
        if (s == source && resolved != null) return;
        unsubscribe.run();
        source = s;
        unsubscribe = s != null ? s.subscribe(themeListener) : () -> {};
        applyTheme(s != null ? s.getEffectiveTheme() : dev.mwtty.mwui.theme.Themes.DEFAULT, false);
    }

    private void applyTheme(Theme inherited, boolean animate) {
        resolved = style != null ? style.apply(inherited) : inherited;
        restyle(resolved, animate);
    }

    private void stateChanged() {
        if (resolved != null) restyle(resolved, true);
    }

    // ---- state ----

    public final boolean isHovering() { return hovering; }
    public final boolean isPressed() { return pressed; }
    public final boolean isFocused() { return focused; }
    public final boolean isDisabled() { return disabled; }
    public final boolean isFocusable() { return focusable; }

    public void setDisabled(boolean disabled) {
        if (this.disabled == disabled) return;
        this.disabled = disabled;
        if (disabled) {
            pressed = false;
            FocusManager fm = ThemeResolver.findFocusManager(this);
            if (fm != null && fm.getFocused() == this) fm.clear();
        }
        stateChanged();
    }

    /** Whether Tab navigation and clicks can focus this component. */
    protected final void setFocusable(boolean focusable) { this.focusable = focusable; }

    public void requestFocus() {
        FocusManager fm = ThemeResolver.findFocusManager(this);
        if (fm != null) fm.focus(this);
    }

    void setFocusedInternal(boolean focused) {
        if (this.focused == focused) return;
        this.focused = focused;
        stateChanged();
    }

    // ---- input ----

    private void handleKey(char ch, int keyCode) {
        if (!focused || disabled) return;
        FocusManager fm = ThemeResolver.findFocusManager(this);
        if (keyCode == UKeyboard.KEY_TAB) {
            boolean shift = UKeyboard.isShiftKeyDown();
            if (!tabWithin(shift) && fm != null) fm.next(shift);
        } else if (keyCode == UKeyboard.KEY_ESCAPE) {
            if (!escape() && fm != null) fm.clear();
        } else if (keyCode == UKeyboard.KEY_ENTER || keyCode == UKeyboard.KEY_SPACE) {
            activate();
        } else {
            onKey(ch, keyCode);
        }
    }

    /**
     * Tab while focused. Components with several stops inside (like the two thumbs of a range slider) return
     * true after moving to the next inner stop; false lets the focus move on to the next component.
     */
    protected boolean tabWithin(boolean backwards) { return false; }

    /** True while this component wants every key, Esc included, so the screen must not treat Esc as "close". */
    public boolean capturesEscape() { return false; }

    /** A key was released while focused. */
    public void keyReleased(int keyCode) { }

    /** Esc while focused. Return true if handled (otherwise focus is cleared). */
    protected boolean escape() { return false; }

    /** Enter/Space while focused. Defaults to behaving like a click. */
    protected void activate() { clicked(); }

    /** Mouse pressed and released on this component (or activated by keyboard). */
    protected void clicked() {}

    /** The Elementa component that receives keyboard events when this one is focused. */
    protected UIComponent focusTarget() { return this; }

    /** Tab / Esc handling for components that delegate typing to an inner component. @return true if handled */
    protected final boolean handleNavigationKey(int keyCode) {
        FocusManager fm = ThemeResolver.findFocusManager(this);
        if (fm == null) return false;
        if (keyCode == UKeyboard.KEY_TAB) { fm.next(UKeyboard.isShiftKeyDown()); return true; }
        if (keyCode == UKeyboard.KEY_ESCAPE) { fm.clear(); return true; }
        return false;
    }

    /** For components whose {@link #focusTarget()} is another component: call when it loses window focus. */
    protected final void notifyFocusLost() {
        FocusManager fm = ThemeResolver.findFocusManager(this);
        if (fm != null) fm.lostFocus(this);
    }

    /** Re-applies theme/state styling now (e.g. after an internal value changed). */
    public final void refresh(boolean animate) { restyle(theme(), animate); }

    /** Any other key while focused. */
    protected void onKey(char ch, int keyCode) {}

    /** Called once per frame before this component is drawn: binds the theme, then {@link #onFrame()}. */
    private void frame() {
        if (!measured) measureNew();
        bind();
        onFrame();
        if (tooltipText != null || tooltipView != null) tooltipTick();
    }

    /** Enough for a width to reach the text inside, the height it wraps to, and whatever adapts to that. */
    private static final int MEASURE_PASSES = 3;
    private boolean measured;

    /**
     * Elementa updates parents before their children, so a container that adapts to its children would be drawn once
     * with sizes they do not have yet: a visible flicker. In a frame with new components, all of them and the
     * containers around them are laid out first, from the inside out.
     */
    private void measureNew() {
        var window = gg.essential.elementa.components.Window.Companion.of(this);
        var pending = new java.util.LinkedHashSet<MWComponent>();
        for (int i = 0; i < MEASURE_PASSES; i++) {
            var found = new java.util.LinkedHashSet<MWComponent>();
            if (collectNew(window, found)) { // a pass may add components, for example the rows of a list
                found.addAll(pending);
                pending = found;
            }
            for (MWComponent c : pending) {
                c.bind();
                c.onFrame();
            }
            window.invalidateCachedConstraints();
        }
    }

    /** Adds the new components under {@code c}, and {@code c} itself if it has any. */
    private static boolean collectNew(gg.essential.elementa.UIComponent c, java.util.Set<MWComponent> out) {
        boolean any = false;
        for (var child : c.getChildren()) any |= collectNew(child, out);
        if (!(c instanceof MWComponent m)) return any;
        any |= !m.measured;
        m.measured = true;
        if (any) out.add(m);
        return any;
    }

    /** Shows {@code text} in a tooltip below this component after it has been hovered for a moment. */
    public final <C extends MWComponent> C tooltip(String text) {
        this.tooltipText = text;
        @SuppressWarnings("unchecked") C self = (C) this;
        return self;
    }

    private float lastMouseX = Float.NaN, lastMouseY = Float.NaN;

    /**
     * The tooltip appears next to the cursor once it has rested on this component for a moment, and goes
     * away as soon as the cursor moves (it comes back after resting again).
     */
    private void tooltipTick() {
        float mx = (float) gg.essential.universal.UMouse.Scaled.getX(), my = (float) gg.essential.universal.UMouse.Scaled.getY();
        boolean moved = Float.isNaN(lastMouseX) || Math.abs(mx - lastMouseX) > 0.5f || Math.abs(my - lastMouseY) > 0.5f;
        lastMouseX = mx;
        lastMouseY = my;
        if (moved) hoverSince = System.nanoTime();
        boolean want = tooltipText != null && hovering && !pressed && System.nanoTime() - hoverSince > 400_000_000L
            && Overlays.hostOrNull(this) != null;
        if (want && tooltipView == null) {
            tooltipView = new Tooltip(tooltipText);
            ThemeRoot host = Overlays.hostOrNull(this);
            tooltipView.moveTo(mx + 10f - host.getLeft(), my + 14f - host.getTop());
            tooltipView.show(this);
        } else if (!want && tooltipView != null) {
            tooltipView.close();
            tooltipView = null;
        }
    }

    /** Per-frame hook, run after the theme is bound and before drawing (theme() is safe here). */
    protected void onFrame() {}

    @Override
    public void draw(UMatrixStack matrixStack) {
        beforeDraw(matrixStack);
        super.draw(matrixStack);
    }
}
