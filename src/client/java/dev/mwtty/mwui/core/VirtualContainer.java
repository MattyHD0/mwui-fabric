package dev.mwtty.mwui.core;

import gg.essential.elementa.UIComponent;
import gg.essential.elementa.components.ScrollComponent;
import gg.essential.elementa.components.Window;
import gg.essential.elementa.constraints.PixelConstraint;

import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.IntFunction;

/**
 * Holds any number of items but only has components for the ones on screen (plus a margin), so its cost per frame
 * depends on the size of the window and not on the number of items. It is as tall as all of its items together,
 * and works at any depth inside scroll areas.
 *
 * <p>Items are created by the factory when they come into view and discarded when they leave it, so whatever they
 * show or edit has to live outside of them. The item holding keyboard focus and its neighbours are kept, which
 * keeps typing and Tab working while it is scrolled away.
 */
public abstract class VirtualContainer extends MWComponent {
    /** Pixels above and below the visible area that also get components: scrolling is applied a frame late. */
    private static final float MARGIN = 80f;

    private final IntFunction<? extends UIComponent> factory;
    private final TreeMap<Integer, UIComponent> items = new TreeMap<>();
    private int count;
    private boolean stale;
    private float appliedHeight = Float.NaN;

    protected VirtualContainer(IntFunction<? extends UIComponent> factory) {
        this.factory = factory;
        getConstraints().setHeight(new PixelConstraint(0f));
    }

    /** Sets the number of items and recreates the visible ones on the next frame, so it is safe from any event. */
    public void reset(int count) {
        this.count = count;
        stale = true;
        applyHeight();
    }

    public final int count() { return count; }

    /** Runs {@code action} on the items that have a component right now. */
    public final void forEachVisible(Consumer<UIComponent> action) { items.values().forEach(action); }

    /** Updates the positions if anything they depend on changed. @return whether they did */
    protected abstract boolean layout();

    /** Height of all items together. */
    protected abstract float contentHeight();

    /** Index of the first item whose bottom edge is below {@code y}; may be past the end. */
    protected abstract int firstBelow(float y);

    /** Index of the last item whose top edge is above {@code y}; may be negative. */
    protected abstract int lastAbove(float y);

    protected abstract void place(int index, UIComponent item);

    @Override
    protected void onFrame() {
        if (stale) {
            stale = false;
            for (UIComponent c : items.values()) removeChild(c);
            items.clear();
        }
        if (layout()) items.forEach(this::place);
        applyHeight();
        if (count == 0) return;

        float top = Float.NEGATIVE_INFINITY, bottom = Float.POSITIVE_INFINITY;
        for (UIComponent c = this; c.getHasParent() && c.getParent() != c; ) {
            c = c.getParent();
            if (c instanceof ScrollComponent || c instanceof Window) {
                top = Math.max(top, c.getTop());
                bottom = Math.min(bottom, c.getBottom());
            }
        }
        float y = getTop();
        // always at least one item, even out of view: containers sized by their children need it for their width
        int first = clamp(firstBelow(top - y - MARGIN));
        int last = Math.max(first, clamp(lastAbove(bottom - y + MARGIN)));
        int focused = focusedIndex();

        items.entrySet().removeIf(e -> {
            if (wanted(e.getKey(), first, last, focused)) return false;
            removeChild(e.getValue());
            return true;
        });
        for (int i = first; i <= last; i++) require(i);
        if (focused >= 0) {
            require(clamp(focused - 1));
            require(clamp(focused + 1));
        }
    }

    private static boolean wanted(int i, int first, int last, int focused) {
        return i >= first && i <= last || focused >= 0 && Math.abs(i - focused) <= 1;
    }

    private int clamp(int index) { return Math.max(0, Math.min(count - 1, index)); }

    private void require(int index) {
        if (items.containsKey(index)) return;
        UIComponent item = factory.apply(index);
        place(index, item);
        // children stay in item order, because Tab follows it
        Map.Entry<Integer, UIComponent> next = items.higherEntry(index);
        if (next == null) addChild(item);
        else insertChildBefore(item, next.getValue());
        items.put(index, item);
    }

    private int focusedIndex() {
        FocusManager fm = ThemeResolver.findFocusManager(this);
        UIComponent c = fm != null ? fm.getFocused() : null;
        while (c != null && c.getHasParent() && c.getParent() != c) {
            if (c.getParent() == this) {
                for (Map.Entry<Integer, UIComponent> e : items.entrySet()) if (e.getValue() == c) return e.getKey();
                return -1;
            }
            c = c.getParent();
        }
        return -1;
    }

    private void applyHeight() {
        float h = contentHeight();
        if (h == appliedHeight) return;
        appliedHeight = h;
        getConstraints().setHeight(new PixelConstraint(h));
    }
}
