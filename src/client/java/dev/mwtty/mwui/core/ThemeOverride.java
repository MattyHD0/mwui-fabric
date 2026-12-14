package dev.mwtty.mwui.core;

import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.ThemeListeners;
import dev.mwtty.mwui.theme.ThemeSource;
import dev.mwtty.mwui.theme.Themes;
import dev.mwtty.mwui.theme.Token;
import gg.essential.elementa.components.UIContainer;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/**
 * Patches the inherited theme for its subtree: it follows the nearest theme above it (live) and then
 * applies {@code change}, e.g. {@code new ThemeOverride(t -> t.with(Tokens.PRIMARY, Color.RED))}.
 */
public class ThemeOverride extends UIContainer implements ThemeSource {
    private final ThemeListeners listeners = new ThemeListeners();
    private final Consumer<Theme> parentListener = parentTheme -> recompute(true);
    private UnaryOperator<Theme> change;
    private ThemeSource bound;
    private Runnable unbind = () -> {};
    private Theme effective;

    public ThemeOverride(UnaryOperator<Theme> change) {
        this.change = Objects.requireNonNull(change);
    }

    public <T> ThemeOverride(Token<T> token, T value) {
        this(t -> t.with(token, value));
    }

    public void setChange(UnaryOperator<Theme> change) {
        this.change = Objects.requireNonNull(change);
        recompute(true);
    }

    @Override
    public Theme getEffectiveTheme() {
        rebind();
        return effective;
    }

    @Override
    public Runnable subscribe(Consumer<Theme> listener) {
        rebind();
        return listeners.add(listener);
    }

    private void rebind() {
        ThemeSource source = getHasParent() ? ThemeResolver.findSource(getParent()) : null;
        if (source == bound && effective != null) return;
        unbind.run();
        bound = source;
        unbind = source != null ? source.subscribe(parentListener) : () -> {};
        recompute(effective != null);
    }

    private void recompute(boolean notify) {
        Theme base = bound != null ? bound.getEffectiveTheme() : Themes.DEFAULT;
        Theme next = change.apply(base);
        if (next.equals(effective)) return;
        effective = next;
        if (notify) listeners.fire(next);
    }
}
