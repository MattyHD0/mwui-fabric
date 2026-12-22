package dev.mwtty.mwui.component.layout;

import dev.mwtty.mwui.core.VirtualContainer;
import dev.mwtty.mwui.theme.Theme;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;

import java.util.function.IntFunction;

/**
 * {@link Flow} for any number of equally tall items: only the ones in view exist as components, so their widths
 * have to be known without creating them.
 */
public class VirtualFlow extends VirtualContainer {
    /** Width in pixels of the item at {@code index}. */
    @FunctionalInterface
    public interface Widths {
        float width(int index, Theme theme);
    }

    private final float itemHeight;
    private final Widths widths;
    private float hGap = 6f, vGap = 6f;
    private float[] x = new float[0];
    /** Index of the first item of each line. */
    private int[] lines = new int[0];
    private int lineCount;
    private float laidOutWidth = Float.NaN;
    private Theme laidOutTheme;

    public VirtualFlow(float itemHeight, Widths widths, IntFunction<? extends UIComponent> item) {
        super(item);
        this.itemHeight = itemHeight;
        this.widths = widths;
        getConstraints().setWidth(new RelativeConstraint(1f));
    }

    public VirtualFlow gap(float horizontal, float vertical) {
        hGap = horizontal;
        vGap = vertical;
        laidOutTheme = null;
        return this;
    }

    @Override
    public void reset(int count) {
        laidOutTheme = null;
        super.reset(count);
    }

    @Override
    protected boolean layout() {
        float width = getWidth();
        if (width == laidOutWidth && theme() == laidOutTheme) return false;
        laidOutWidth = width;
        laidOutTheme = theme();
        x = new float[count()];
        lines = new int[count()];
        lineCount = 0;
        float at = 0f;
        for (int i = 0; i < count(); i++) {
            float w = widths.width(i, laidOutTheme);
            if (i == 0 || at + w > width && at > 0f) {
                at = 0f;
                lines[lineCount++] = i;
            }
            x[i] = at;
            at += w + hGap;
        }
        return true;
    }

    @Override
    protected float contentHeight() { return count() == 0 || lineCount == 0 ? 0f : lineCount * (itemHeight + vGap) - vGap; }

    @Override
    protected int firstBelow(float y) {
        int line = (int) Math.floor((y + vGap) / (itemHeight + vGap));
        return line >= lineCount ? count() : lines[Math.max(0, line)];
    }

    @Override
    protected int lastAbove(float y) {
        int line = (int) Math.ceil(y / (itemHeight + vGap)) - 1;
        return line < 0 ? -1 : line + 1 >= lineCount ? count() - 1 : lines[line + 1] - 1;
    }

    @Override
    protected void place(int index, UIComponent item) {
        int line = java.util.Arrays.binarySearch(lines, 0, lineCount, index);
        if (line < 0) line = -line - 2;
        item.getConstraints().setX(new PixelConstraint(x[index]));
        item.getConstraints().setY(new PixelConstraint(line * (itemHeight + vGap)));
    }
}
