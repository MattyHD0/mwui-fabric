package dev.mwtty.mwui.component.feedback;

import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.constraints.PixelConstraint;

/** Small hint bubble shown next to the cursor. Usually created through {@code component.tooltip("text")}. */
public class Tooltip extends OverlayBox {
    private final Label label;
    private float appliedWidth = Float.NaN;

    public Tooltip(String text) {
        placement(Placement.MANUAL);
        scrim(Scrim.NONE);
        closeOnEscape(false);
        closeWithAnchor(true);
        padding(Tokens.SPACING_SM);
        radiusToken(Tokens.RADIUS_SM);
        fillToken(Tokens.SURFACE_VARIANT);
        shadow(false);
        autoHeight();
        label = new Label(text);
        body().addChild(label);
    }

    @Override
    protected void onFrame() {
        super.onFrame();
        Theme t = theme();
        float w = label.getWidth() + 2f * t.get(Tokens.SPACING_SM) + 2f * t.get(Tokens.BORDER_WIDTH);
        if (w != appliedWidth) {
            appliedWidth = w;
            getConstraints().setWidth(new PixelConstraint(w));
        }
    }
}
