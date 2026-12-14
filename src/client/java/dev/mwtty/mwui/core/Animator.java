package dev.mwtty.mwui.core;

import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.constraints.ConstantColorConstraint;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.animation.AnimatingConstraints;

import java.awt.Color;

/** Theme-aware animation helpers (duration and easing come from the motion tokens). */
public final class Animator {
    private Animator() {}

    /** Elementa can only animate components that are in a Window; before that, changes apply instantly. */
    static boolean attached(UIComponent c) {
        UIComponent top = c;
        while (top.getHasParent()) {
            UIComponent next = top.getParent();
            if (next == top) break;
            top = next;
        }
        return top instanceof gg.essential.elementa.components.Window;
    }

    public static void color(UIComponent c, Color target, Theme theme, boolean animate) {
        gg.essential.elementa.constraints.ColorConstraint constraint = new ConstantColorConstraint(target);
        // a colour set while the overlay around it is fading must keep following the fade, or it pops to full opacity
        dev.mwtty.mwui.component.feedback.OverlayBox box = dev.mwtty.mwui.component.feedback.OverlayBox.ownerOf(c);
        if (box != null && box.isFading()) constraint = box.fadeWrap(constraint);
        float duration = theme.get(Tokens.ANIM_DURATION);
        if (!animate || duration <= 0f || !attached(c)) {
            c.getConstraints().setColor(constraint);
            return;
        }
        AnimatingConstraints anim = c.makeAnimation();
        anim.setColorAnimation(theme.get(Tokens.ANIM_STRATEGY), duration, constraint);
        c.animateTo(anim);
    }

    public static void width(UIComponent c, gg.essential.elementa.constraints.WidthConstraint target, Theme theme, boolean animate) {
        float duration = theme.get(Tokens.ANIM_DURATION);
        if (!animate || duration <= 0f || !attached(c)) {
            c.getConstraints().setWidth(target);
            return;
        }
        AnimatingConstraints anim = c.makeAnimation();
        anim.setWidthAnimation(theme.get(Tokens.ANIM_STRATEGY), duration, target);
        c.animateTo(anim);
    }

    /** Moves {@code c} to an absolute pixel x offset (relative to its parent). */
    public static void x(UIComponent c, float px, Theme theme, boolean animate) {
        PixelConstraint constraint = new PixelConstraint(px);
        float duration = theme.get(Tokens.ANIM_DURATION);
        if (!animate || duration <= 0f || !attached(c)) {
            c.getConstraints().setX(constraint);
            return;
        }
        AnimatingConstraints anim = c.makeAnimation();
        anim.setXAnimation(theme.get(Tokens.ANIM_STRATEGY), duration, constraint);
        c.animateTo(anim);
    }
}
