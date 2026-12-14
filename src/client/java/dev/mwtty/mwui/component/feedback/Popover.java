package dev.mwtty.mwui.component.feedback;

import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.constraints.PixelConstraint;

/**
 * Floating panel anchored below (or above, when there is no room) another component. Clicking outside
 * closes it, and so does Esc through {@code ThemeRoot.closeTopOverlay()}. Put content in {@link #body()}.
 */
public class Popover extends OverlayBox {
    public Popover() {
        placement(Placement.BELOW);
        scrim(Scrim.TRANSPARENT);
        padding(Tokens.SPACING_SM);
        radiusToken(Tokens.RADIUS_MD);
    }

    public Popover size(float width, float height) {
        getConstraints().setWidth(new PixelConstraint(width));
        getConstraints().setHeight(new PixelConstraint(height));
        return this;
    }
}
