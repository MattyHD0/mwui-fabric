package dev.mwtty.mwui.core;

import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.ThemeListeners;
import dev.mwtty.mwui.theme.ThemeSource;
import dev.mwtty.mwui.theme.Themes;
import gg.essential.elementa.components.UIContainer;

import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/**
 * Provides a theme to every MWUI component below it, and owns their keyboard focus. Can be placed
 * anywhere in the tree (also nested): descendants use the nearest root above them.
 */
public class ThemeRoot extends UIContainer implements ThemeSource {
    private final ThemeListeners listeners = new ThemeListeners();
    private final FocusManager focusManager = new FocusManager(this);
    private final java.util.ArrayDeque<Runnable> overlays = new java.util.ArrayDeque<>();
    private Theme theme;

    public ThemeRoot() { this(Themes.DEFAULT); }

    public ThemeRoot(Theme theme) { this.theme = theme; }

    public Theme getTheme() { return theme; }

    /** Hot-swaps the theme: every descendant restyles (animated). */
    public void setTheme(Theme theme) {
        if (theme.equals(this.theme)) return;
        this.theme = theme;
        listeners.fire(getEffectiveTheme());
    }

    public void updateTheme(UnaryOperator<Theme> change) { setTheme(change.apply(theme)); }

    /** Registers an open overlay's close action; the most recent one is closed first (Esc). */
    public void pushOverlay(Runnable closer) {
        overlays.remove(closer);
        overlays.addLast(closer);
    }

    public void removeOverlay(Runnable closer) { overlays.remove(closer); }

    /** Whether a popover, dialog or other overlay that Esc would close is open. */
    public boolean hasOpenOverlay() { return !overlays.isEmpty(); }

    /** Closes the topmost open overlay (popover, dialog, ...). @return false when none was open */
    public boolean closeTopOverlay() {
        Runnable top = overlays.peekLast();
        if (top == null) return false;
        top.run();
        return true;
    }

    public FocusManager getFocusManager() { return focusManager; }

    @Override
    public Theme getEffectiveTheme() { return theme; }

    @Override
    public Runnable subscribe(Consumer<Theme> listener) { return listeners.add(listener); }
}
