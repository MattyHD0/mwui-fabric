package dev.mwtty.mwui.component.layout;

import dev.mwtty.mwui.core.Sizes;
import dev.mwtty.mwui.core.RoundedBox;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Token;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.components.UIContainer;
import gg.essential.elementa.constraints.AdditiveConstraint;
import gg.essential.elementa.constraints.ChildBasedSizeConstraint;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;

/** Card: a {@link RoundedBox} with padding. Put children in {@link #body()}, or use {@link #add}. */
public class Panel extends RoundedBox {
    private final UIContainer body = new UIContainer();
    private Token<Float> paddingToken = Tokens.SPACING_LG;
    private boolean autoHeight;
    private float appliedPad = Float.NaN;
    private float appliedHeight = Float.NaN;

    public Panel() {
        radiusToken(Tokens.RADIUS_LG);
        content().addChild(body);
    }

    public UIContainer body() { return body; }

    public Panel add(UIComponent... children) {
        for (UIComponent c : children) body.addChild(c);
        return this;
    }

    /** Which spacing token pads the body (default {@code SPACING_LG}). */
    public Panel padding(Token<Float> token) {
        paddingToken = token;
        appliedPad = Float.NaN;
        return this;
    }

    /** Makes the panel as tall as its content (plus padding) instead of using the height constraint. */
    public Panel autoHeight() {
        autoHeight = true;
        appliedPad = Float.NaN;
        return this;
    }

    @Override
    protected void restyle(Theme t, boolean animate) {
        super.restyle(t, animate);
        float pad = t.get(paddingToken);
        if (pad == appliedPad) return;
        appliedPad = pad;
        body.getConstraints().setX(new PixelConstraint(pad));
        body.getConstraints().setY(new PixelConstraint(pad));
        body.getConstraints().setWidth(Sizes.relativeMinus(2f * pad));
        body.getConstraints().setHeight(autoHeight
            ? new ChildBasedSizeConstraint()
            : Sizes.relativeMinus(2f * pad));
    }

    @Override
    protected void onFrame() {
        super.onFrame();
        if (!autoHeight) return;
        Theme t = theme();
        float h = body.getHeight() + 2f * t.get(paddingToken) + 2f * t.get(Tokens.BORDER_WIDTH);
        if (h != appliedHeight) {
            appliedHeight = h;
            getConstraints().setHeight(new PixelConstraint(h));
        }
    }
}
