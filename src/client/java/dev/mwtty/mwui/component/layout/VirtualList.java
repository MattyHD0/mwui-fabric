package dev.mwtty.mwui.component.layout;

import dev.mwtty.mwui.core.VirtualContainer;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Themes;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;

import java.util.function.Function;
import java.util.function.IntFunction;

/**
 * Vertical list for any number of equally tall rows: only the rows in view exist as components. Put it inside a
 * {@link ScrollPanel}, and call {@link #reset} when the items change.
 */
public class VirtualList extends VirtualContainer {
    private final Function<Theme, Float> rowHeight;
    private Function<Theme, Float> gap = t -> 0f;
    private float height, spacing;

    public VirtualList(float rowHeight, IntFunction<? extends UIComponent> row) { this(t -> rowHeight, row); }

    /** @param row creates the component for an index; its height has to match {@code rowHeight} */
    public VirtualList(Function<Theme, Float> rowHeight, IntFunction<? extends UIComponent> row) {
        super(row);
        this.rowHeight = rowHeight;
        height = rowHeight.apply(Themes.DEFAULT); // until the real theme is known, on the first frame
        getConstraints().setWidth(new RelativeConstraint(1f));
    }

    public VirtualList gap(float pixels) { return gap(t -> pixels); }

    public VirtualList gap(Function<Theme, Float> gap) {
        this.gap = gap;
        spacing = gap.apply(Themes.DEFAULT);
        return this;
    }

    @Override
    protected boolean layout() {
        float h = rowHeight.apply(theme()), g = gap.apply(theme());
        if (h == height && g == spacing) return false;
        height = h;
        spacing = g;
        return true;
    }

    @Override
    protected float contentHeight() { return count() == 0 ? 0f : count() * (height + spacing) - spacing; }

    @Override
    protected int firstBelow(float y) { return (int) Math.floor((y + spacing) / (height + spacing)); }

    @Override
    protected int lastAbove(float y) { return (int) Math.ceil(y / (height + spacing)) - 1; }

    @Override
    protected void place(int index, UIComponent row) {
        row.getConstraints().setY(new PixelConstraint(index * (height + spacing)));
    }
}
