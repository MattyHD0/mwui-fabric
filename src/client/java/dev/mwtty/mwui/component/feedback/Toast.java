package dev.mwtty.mwui.component.feedback;

import dev.mwtty.mwui.component.display.Paragraph;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.constraints.PixelConstraint;

import java.awt.Color;

/** A transient notification card. Use {@link Toasts#show}. */
public class Toast extends OverlayBox {
    public enum Type { INFO, SUCCESS, WARNING, DANGER }

    private final Type type;

    public Toast(String message, Type type) {
        this.type = type;
        placement(Placement.MANUAL);
        slideFromBelow(true, 14f); // toasts rise from the bottom edge
        scrim(Scrim.NONE);
        closeOnEscape(false);
        padding(Tokens.SPACING_MD);
        radiusToken(Tokens.RADIUS_MD);
        autoHeight();
        getConstraints().setWidth(new PixelConstraint(240f));
        body().addChild(new Paragraph(message));
    }

    @Override
    protected Color resolveBorder(Theme t) {
        return switch (type) {
            case INFO -> t.get(Tokens.PRIMARY);
            case SUCCESS -> t.get(Tokens.SUCCESS);
            case WARNING -> t.get(Tokens.WARNING);
            case DANGER -> t.get(Tokens.DANGER);
        };
    }

    @Override
    protected void clicked() { close(); }
}
