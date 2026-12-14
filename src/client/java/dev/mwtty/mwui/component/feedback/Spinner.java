package dev.mwtty.mwui.component.feedback;

import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.theme.Colors;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.components.UIBlock;
import gg.essential.elementa.constraints.PixelConstraint;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/** Loading indicator: eight dots in a ring whose brightness chases around. */
public class Spinner extends MWComponent {
    private static final int DOTS = 8;
    private final List<UIBlock> dots = new ArrayList<>();
    private int step = -1;
    private final float size;

    public Spinner() { this(16f); }

    public Spinner(float size) {
        this.size = size;
        getConstraints().setWidth(new PixelConstraint(size));
        getConstraints().setHeight(new PixelConstraint(size));
        float dot = Math.max(2f, Math.round(size / 6f));
        float radius = (size - dot) / 2f;
        for (int i = 0; i < DOTS; i++) {
            double a = i * 2 * Math.PI / DOTS - Math.PI / 2;
            UIBlock b = new UIBlock(new Color(0, 0, 0, 0));
            b.getConstraints().setX(new PixelConstraint(Math.round(radius + radius * (float) Math.cos(a))));
            b.getConstraints().setY(new PixelConstraint(Math.round(radius + radius * (float) Math.sin(a))));
            b.getConstraints().setWidth(new PixelConstraint(dot));
            b.getConstraints().setHeight(new PixelConstraint(dot));
            addChild(b);
            dots.add(b);
        }
    }

    @Override
    protected void onFrame() {
        int now = (int) (System.nanoTime() / 100_000_000L) % DOTS; // 10 steps a second
        if (now != step) {
            step = now;
            paint(theme());
        }
    }

    @Override
    protected void restyle(Theme t, boolean animate) { paint(t); }

    private void paint(Theme t) {
        Color c = t.get(Tokens.PRIMARY);
        for (int i = 0; i < DOTS; i++) {
            int behind = Math.floorMod(step - i, DOTS); // 0 = head, larger = older
            dots.get(i).getConstraints().setColor(new gg.essential.elementa.constraints.ConstantColorConstraint(
                Colors.alpha(c, 1f - behind / (float) DOTS * 0.85f)));
        }
    }
}
