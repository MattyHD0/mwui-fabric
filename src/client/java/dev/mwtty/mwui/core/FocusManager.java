package dev.mwtty.mwui.core;

import gg.essential.elementa.UIComponent;

import java.util.ArrayList;
import java.util.List;

/** Keyboard focus for the MWUI components below one {@link ThemeRoot}. Tab order is tree order. */
public final class FocusManager {
    private final UIComponent root;
    private MWComponent focused;

    FocusManager(UIComponent root) {
        this.root = root;
    }

    public MWComponent getFocused() { return focused; }

    public void focus(MWComponent c) {
        if (c == focused) {
            // Elementa drops window focus after any click that did not ask for it again, so a second click on the
            // already-focused component must re-request it or the focus would be lost.
            if (c != null) c.focusTarget().grabWindowFocus();
            return;
        }
        clear();
        if (c == null || c.isDisabled()) return;
        focused = c;
        c.setFocusedInternal(true);
        c.focusTarget().grabWindowFocus();
    }

    public void clear() {
        MWComponent old = focused;
        if (old == null) return;
        focused = null; // first, so the focus-lost callback below does not recurse
        old.setFocusedInternal(false);
        old.focusTarget().releaseWindowFocus();
    }

    /** Called by a component when Elementa reports it lost window focus on its own. */
    void lostFocus(MWComponent c) {
        if (focused == c) {
            focused = null;
            c.setFocusedInternal(false);
        }
    }

    public void next(boolean reverse) {
        List<MWComponent> order = new ArrayList<>();
        collect(root, order);
        if (order.isEmpty()) return;
        int i = order.indexOf(focused);
        int n = order.size();
        int target = reverse ? (i <= 0 ? n - 1 : i - 1) : (i + 1) % n;
        focus(order.get(target));
    }

    private static void collect(UIComponent c, List<MWComponent> out) {
        for (UIComponent child : c.getChildren()) {
            if (child instanceof MWComponent mw && mw.isFocusable() && !mw.isDisabled()) out.add(mw);
            collect(child, out);
        }
    }
}
