package dev.mwtty.mwui.component.feedback;

import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.constraints.PixelConstraint;

/**
 * Centred dialog over a dimmed backdrop. Content goes in {@link #body()} (the height follows it).
 * Click outside (if enabled) or Esc via {@code ThemeRoot.closeTopOverlay()} closes it.
 */
public class Modal extends OverlayBox {
    public Modal(float width) {
        placement(Placement.CENTER);
        scrim(Scrim.DIM);
        padding(Tokens.SPACING_XL);
        radiusToken(Tokens.RADIUS_LG);
        autoHeight();
        getConstraints().setWidth(new PixelConstraint(width));
    }
}
