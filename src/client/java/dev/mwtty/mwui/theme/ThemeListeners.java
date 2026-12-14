package dev.mwtty.mwui.theme;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Consumer;

/** Weakly-held listener set, so discarded components never leak through a long-lived theme root. */
public final class ThemeListeners {
    private final Set<Consumer<Theme>> listeners = Collections.newSetFromMap(new WeakHashMap<>());

    public Runnable add(Consumer<Theme> listener) {
        listeners.add(listener);
        return () -> listeners.remove(listener);
    }

    public void fire(Theme theme) {
        for (Consumer<Theme> l : new ArrayList<>(listeners)) l.accept(theme);
    }
}
