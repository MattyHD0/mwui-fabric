package dev.mwtty.mwui.core;

import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.ThemeSource;
import dev.mwtty.mwui.theme.Themes;
import gg.essential.elementa.UIComponent;

public final class ThemeResolver {
    private ThemeResolver() {}

    /** Nearest theme provider at or above {@code start}, or null when there is none. */
    public static ThemeSource findSource(UIComponent start) {
        UIComponent c = start;
        while (c != null) {
            if (c instanceof ThemeSource s) return s;
            if (!c.getHasParent()) return null;
            UIComponent next = c.getParent();
            if (next == c) return null; // Window is its own parent
            c = next;
        }
        return null;
    }

    public static Theme resolve(UIComponent c) {
        ThemeSource s = findSource(c);
        return s != null ? s.getEffectiveTheme() : Themes.DEFAULT;
    }

    /** Nearest {@link ThemeRoot} at or above {@code start}, or null. */
    public static ThemeRoot findRoot(UIComponent start) {
        UIComponent c = start;
        while (c != null) {
            if (c instanceof ThemeRoot r) return r;
            if (!c.getHasParent()) return null;
            UIComponent next = c.getParent();
            if (next == c) return null;
            c = next;
        }
        return null;
    }

    /** Focus manager of the nearest {@link ThemeRoot} above {@code start}, or null. */
    public static FocusManager findFocusManager(UIComponent start) {
        ThemeRoot root = findRoot(start);
        return root != null ? root.getFocusManager() : null;
    }
}
