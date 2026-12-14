package dev.mwtty.mwui.component.layout;

import dev.mwtty.mwui.core.MWComponent;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;

import java.util.ArrayList;
import java.util.List;

/**
 * Fixed number of equal-width columns; children fill the cells row by row and are stretched to the cell
 * width. A row is as tall as its tallest child. Do not put it inside a parent whose width depends on its children.
 */
public class Grid extends MWComponent {
    private final int columns;
    private float gap = 8f;
    private final List<UIComponent> cells = new ArrayList<>();
    private float[] applied = new float[0];

    public Grid(int columns) {
        this.columns = Math.max(1, columns);
        getConstraints().setWidth(new RelativeConstraint(1f));
        getConstraints().setHeight(new PixelConstraint(0f));
    }

    public Grid gap(float gap) { this.gap = gap; applied = new float[0]; return this; }

    public Grid add(UIComponent... children) {
        for (UIComponent c : children) {
            cells.add(c);
            addChild(c);
        }
        applied = new float[0];
        return this;
    }

    @Override
    protected void onFrame() {
        super.onFrame();
        float width = getWidth();
        if (width <= 0f || cells.isEmpty()) return;
        float cellW = (width - gap * (columns - 1)) / columns;
        int rows = (cells.size() + columns - 1) / columns;
        float[] next = new float[2 + rows];
        next[0] = cellW;
        next[1] = cells.size();
        for (int i = 0; i < cells.size(); i++) next[2 + i / columns] = Math.max(next[2 + i / columns], cells.get(i).getHeight());
        if (java.util.Arrays.equals(next, applied)) return;
        applied = next;
        float y = 0f;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < columns && r * columns + c < cells.size(); c++) {
                UIComponent cell = cells.get(r * columns + c);
                cell.getConstraints().setX(new PixelConstraint(c * (cellW + gap)));
                cell.getConstraints().setY(new PixelConstraint(y));
                cell.getConstraints().setWidth(new PixelConstraint(cellW));
            }
            y += next[2 + r] + gap;
        }
        getConstraints().setHeight(new PixelConstraint(Math.max(0f, y - gap)));
    }
}
