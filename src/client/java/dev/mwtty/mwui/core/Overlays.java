package dev.mwtty.mwui.core;

import gg.essential.elementa.UIComponent;

/** Overlays (popovers, dialogs, tooltips, toasts) are attached to the nearest {@link ThemeRoot} above their owner. */
public final class Overlays {
    private Overlays() {}

    public static ThemeRoot host(UIComponent owner) {
        ThemeRoot root = ThemeResolver.findRoot(owner);
        if (root == null) throw new IllegalStateException("Overlays need a ThemeRoot above the owner component");
        return root;
    }

    public static ThemeRoot hostOrNull(UIComponent owner) { return ThemeResolver.findRoot(owner); }
}
