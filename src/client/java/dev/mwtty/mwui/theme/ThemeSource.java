package dev.mwtty.mwui.theme;

import java.util.function.Consumer;

/** Something in the component tree that provides a theme to its descendants. */
public interface ThemeSource {
    Theme getEffectiveTheme();

    /**
     * Registers a listener fired when the effective theme changes. The source only holds the listener
     * weakly: the caller must keep a strong reference to it for as long as it wants notifications.
     *
     * @return a handle that removes the listener
     */
    Runnable subscribe(Consumer<Theme> listener);
}
