package dev.mwtty.mwui.component.layout;

import dev.mwtty.mwui.core.Deferred;
import dev.mwtty.mwui.core.MWComponent;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Wrapping layout: children flow left to right and start a new row when the next one does not fit. */
public class Flow extends MWComponent {
    private float hGap = 6f, vGap = 6f;
    private float[] applied = new float[0];

    public Flow() {
        getConstraints().setWidth(new RelativeConstraint(1f));
        getConstraints().setHeight(new PixelConstraint(0f));
    }

    public Flow gap(float horizontal, float vertical) {
        hGap = horizontal;
        vGap = vertical;
        applied = new float[0];
        return this;
    }

    public Flow add(UIComponent... children) {
        for (UIComponent c : children) {
            c.getConstraints().setX(new PixelConstraint(0f));
            c.getConstraints().setY(new PixelConstraint(0f));
            addChild(c);
        }
        return this;
    }

    /** Removes every child at the end of the tick (never mid-event), then runs {@code after}. */
    public void clearLater(Runnable after) {
        Deferred.later(() -> {
            for (UIComponent c : new ArrayList<>(getChildren())) removeChild(c);
            applied = new float[0];
            after.run();
        });
    }

    @Override
    protected void onFrame() {
        float width = getWidth();
        List<UIComponent> kids = getChildren();
        float[] next = new float[kids.size() * 2 + 2];
        float x = 0f, y = 0f, rowH = 0f;
        for (int i = 0; i < kids.size(); i++) {
            UIComponent c = kids.get(i);
            float w = c.getWidth(), h = c.getHeight();
            if (x > 0f && x + w > width) {
                x = 0f;
                y += rowH + vGap;
                rowH = 0f;
            }
            next[i * 2] = x;
            next[i * 2 + 1] = y;
            x += w + hGap;
            rowH = Math.max(rowH, h);
        }
        next[next.length - 2] = y + rowH;
        next[next.length - 1] = width;
        if (Arrays.equals(next, applied)) return;
        applied = next;
        for (int i = 0; i < kids.size(); i++) {
            kids.get(i).getConstraints().setX(new PixelConstraint(next[i * 2]));
            kids.get(i).getConstraints().setY(new PixelConstraint(next[i * 2 + 1]));
        }
        getConstraints().setHeight(new PixelConstraint(next[next.length - 2]));
    }
}
