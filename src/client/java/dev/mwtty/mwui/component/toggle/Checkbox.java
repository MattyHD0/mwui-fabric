package dev.mwtty.mwui.component.toggle;

import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.core.Animator;
import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.core.RoundedBox;
import dev.mwtty.mwui.state.Observable;
import dev.mwtty.mwui.theme.Colors;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.components.UIBlock;
import gg.essential.elementa.constraints.CenterConstraint;
import gg.essential.elementa.constraints.PixelConstraint;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/** Checkbox with an optional label and an indeterminate (dash) state. The check mark is drawn from pixels, no assets. */
public class Checkbox extends MWComponent {
    private static final float BOX = 16f;
    /** Check mark path in box-content pixels (each point is a 2x2 block). */
    private static final int[][] CHECK = {{3, 7}, {4, 8}, {5, 9}, {6, 8}, {7, 7}, {8, 6}, {9, 5}, {10, 4}};

    private final Observable<Boolean> value;
    private final RoundedBox box = new RoundedBox();
    private final List<UIBlock> checkBlocks = new ArrayList<>();
    private final UIBlock dash;
    private final Label text;
    private boolean indeterminate;
    private float appliedWidth = Float.NaN;

    public Checkbox(boolean initial) { this(null, initial); }

    public Checkbox(String label, boolean initial) {
        this.value = Observable.of(initial);
        setFocusable(true);
        getConstraints().setWidth(new PixelConstraint(BOX));
        getConstraints().setHeight(new PixelConstraint(BOX));

        box.radiusToken(Tokens.RADIUS_SM)
            .fill(t -> isDisabled() ? t.get(Tokens.SURFACE_VARIANT) : markVisible() ? accent(t) : t.get(Tokens.SURFACE))
            .border(t -> isFocused() ? t.get(Tokens.BORDER_FOCUS)
                : markVisible() ? accent(t)
                : isHovering() ? Colors.mix(t.get(Tokens.BORDER), t.get(Tokens.TEXT), 0.3f) : t.get(Tokens.BORDER));
        box.getConstraints().setX(new PixelConstraint(0f));
        box.getConstraints().setY(new CenterConstraint());
        box.getConstraints().setWidth(new PixelConstraint(BOX));
        box.getConstraints().setHeight(new PixelConstraint(BOX));
        addChild(box);

        for (int[] p : CHECK) checkBlocks.add(mark(p[0], p[1], 2f, 2f));
        dash = mark(3, 6, 8f, 2f);

        if (label != null) {
            text = new Label(label);
            text.getConstraints().setX(new PixelConstraint(BOX + 8f));
            text.getConstraints().setY(new CenterConstraint());
            addChild(text);
        } else {
            text = null;
        }
        value.onChange(v -> refresh(true));
    }

    private UIBlock mark(float x, float y, float w, float h) {
        UIBlock b = new UIBlock(new Color(0, 0, 0, 0));
        b.getConstraints().setX(new PixelConstraint(x));
        b.getConstraints().setY(new PixelConstraint(y));
        b.getConstraints().setWidth(new PixelConstraint(w));
        b.getConstraints().setHeight(new PixelConstraint(h));
        box.content().addChild(b);
        return b;
    }

    public Observable<Boolean> value() { return value; }

    public boolean isChecked() { return value.get(); }

    public Checkbox setChecked(boolean checked) {
        indeterminate = false;
        value.set(checked);
        return this;
    }

    public boolean isIndeterminate() { return indeterminate; }

    public Checkbox setIndeterminate(boolean indeterminate) {
        this.indeterminate = indeterminate;
        refresh(true);
        return this;
    }

    private boolean markVisible() { return indeterminate || value.get(); }

    private Color accent(Theme t) {
        Color c = t.get(Tokens.PRIMARY);
        return isDisabled() ? Colors.mix(c, t.get(Tokens.BACKGROUND), 0.55f) : c;
    }

    @Override
    protected void clicked() {
        if (isDisabled()) return;
        if (indeterminate) {
            indeterminate = false;
            value.set(true);
            refresh(true);
        } else {
            value.set(!value.get());
        }
    }

    /** Sized from the measured label each frame (a ChildBasedSizeConstraint came out too narrow). */
    @Override
    protected void onFrame() {
        float w = text == null ? BOX : BOX + 8f + text.getWidth();
        if (w == appliedWidth) return;
        appliedWidth = w;
        getConstraints().setWidth(new PixelConstraint(w));
    }

    @Override
    protected void restyle(Theme t, boolean animate) {
        box.refresh(animate);
        Color on = isDisabled() ? Colors.alpha(t.get(Tokens.ON_PRIMARY), 0.6f) : t.get(Tokens.ON_PRIMARY);
        Color off = Colors.transparent(on);
        boolean check = value.get() && !indeterminate;
        for (UIBlock b : checkBlocks) Animator.color(b, check ? on : off, t, animate);
        Animator.color(dash, indeterminate ? on : off, t, animate);
    }
}
