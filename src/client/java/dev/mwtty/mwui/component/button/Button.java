package dev.mwtty.mwui.component.button;

import dev.mwtty.mwui.component.display.Icon;
import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.core.RoundedBox;
import dev.mwtty.mwui.theme.Colors;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Token;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.constraints.AdditiveConstraint;
import gg.essential.elementa.constraints.CenterConstraint;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.WidthConstraint;
import gg.essential.elementa.constraints.XConstraint;

import java.awt.Color;

public class Button extends RoundedBox {
    public enum Variant { PRIMARY, SECONDARY, OUTLINE, GHOST, DANGER }

    public enum Size {
        SM(Tokens.CONTROL_HEIGHT_SM), MD(Tokens.CONTROL_HEIGHT_MD), LG(Tokens.CONTROL_HEIGHT_LG);
        final Token<Float> height;
        Size(Token<Float> height) { this.height = height; }
    }

    private static final float ICON_SIZE = 8f, ICON_GAP = 3f;
    /** Part of the padding taken off on the side of the icon: it weighs less than the text, so equal margins look shifted to the right. */
    private static final float ICON_PAD_CUT = 0.25f;

    private final Label label;
    private Icon icon;
    private Variant variant;
    private Size size = Size.MD;
    private Runnable onClick = () -> {};
    private boolean autoWidth = true;
    private float appliedWidth = Float.NaN;
    private float appliedHeight = Float.NaN;
    private float appliedLabelWidth = Float.NaN, appliedCut = Float.NaN;

    public Button(String text) { this(text, Variant.PRIMARY); }

    public Button(String text, Variant variant) {
        variant(variant);
        setFocusable(true);
        label = new Label(text).display().color(this::textColor);
        label.getConstraints().setX(new CenterConstraint());
        label.getConstraints().setY(new CenterConstraint());
        content().addChild(label);
    }

    /** Whether Tab and clicks can focus this button (on by default). */
    public Button focusable(boolean focusable) { setFocusable(focusable); return this; }

    public Button onClick(Runnable action) { this.onClick = action; return this; }

    public Button variant(Variant variant) {
        this.variant = variant;
        hollowBorder(ghostLike()); // the fill is see-through
        return this;
    }

    public Button size(Size size) { this.size = size; return this; }

    public Button setText(String text) { label.setText(text); return this; }

    /** Glyph before the text, in the same colour; with an empty text it is alone in the middle. */
    public Button icon(Icon.Glyph glyph) {
        if (icon != null) {
            icon.glyph(glyph);
            return this;
        }
        icon = new Icon(glyph, ICON_SIZE).color(this::textColor);
        icon.getConstraints().setX(new CenterConstraint());
        icon.getConstraints().setY(new CenterConstraint());
        content().addChild(icon);
        return this;
    }

    /** Stops sizing to the text; the width is then whatever you put in the constraints. */
    public Button width(WidthConstraint width) {
        autoWidth = false;
        getConstraints().setWidth(width);
        return this;
    }

    @Override
    protected void clicked() { if (!isDisabled()) onClick.run(); }

    private boolean solid() { return variant == Variant.PRIMARY || variant == Variant.DANGER; }

    private boolean ghostLike() { return variant == Variant.OUTLINE || variant == Variant.GHOST; }

    private Color textColor(Theme t) {
        if (solid()) return isDisabled() ? Colors.alpha(t.get(Tokens.ON_PRIMARY), 0.6f) : t.get(Tokens.ON_PRIMARY);
        return isDisabled() ? t.get(Tokens.TEXT_DISABLED) : t.get(Tokens.TEXT);
    }

    @Override
    protected Color resolveFill(Theme t) {
        Color bg = t.get(Tokens.BACKGROUND);
        Color base = switch (variant) {
            case PRIMARY -> t.get(Tokens.PRIMARY);
            case DANGER -> t.get(Tokens.DANGER);
            case SECONDARY -> t.get(Tokens.SURFACE_VARIANT);
            default -> Colors.transparent(t.get(Tokens.SURFACE_VARIANT));
        };
        if (isDisabled()) return ghostLike() ? base : Colors.mix(base, bg, 0.55f);
        if (isPressed()) return ghostLike() ? Colors.mix(t.get(Tokens.SURFACE_VARIANT), bg, 0.3f) : Colors.mix(base, bg, 0.2f);
        if (isHovering()) return ghostLike() ? t.get(Tokens.SURFACE_VARIANT) : Colors.mix(base, t.get(Tokens.TEXT), 0.12f);
        return base;
    }

    @Override
    protected Color resolveBorder(Theme t) {
        if (isFocused()) return t.get(Tokens.BORDER_FOCUS);
        return switch (variant) {
            case PRIMARY, DANGER -> resolveFill(t);
            case GHOST -> Colors.transparent(t.get(Tokens.BORDER));
            default -> isDisabled() ? Colors.alpha(t.get(Tokens.BORDER), 0.5f)
                : isHovering() ? Colors.mix(t.get(Tokens.BORDER), t.get(Tokens.TEXT), 0.25f) : t.get(Tokens.BORDER);
        };
    }

    @Override
    protected void restyle(Theme t, boolean animate) {
        super.restyle(t, animate);
        label.refresh(animate);
        if (icon != null) icon.refresh(animate);
        float h = t.get(size.height);
        if (h != appliedHeight) {
            appliedHeight = h;
            getConstraints().setHeight(new PixelConstraint(h));
        }
    }

    private static XConstraint centered(float offset) {
        return new AdditiveConstraint(new CenterConstraint(), new PixelConstraint(offset));
    }

    @Override
    protected void onFrame() {
        super.onFrame();
        Theme t = theme();
        float pad = t.get(size == Size.SM ? Tokens.SPACING_MD : Tokens.SPACING_LG);
        float textW = label.getWidth();
        float cut = icon != null && textW > 0f ? pad * ICON_PAD_CUT : 0f;
        if (icon != null && (textW != appliedLabelWidth || cut != appliedCut)) {
            appliedLabelWidth = textW;
            appliedCut = cut;
            boolean both = textW > 0f;
            if (both) icon.besideText();
            else icon.getConstraints().setY(new CenterConstraint());
            icon.getConstraints().setX(centered(both ? -(textW + ICON_GAP + cut) / 2f : 0f));
            label.getConstraints().setX(centered(both ? (ICON_SIZE + ICON_GAP - cut) / 2f : 0f));
        }
        if (!autoWidth) return;
        float inner = icon == null ? textW : textW > 0f ? ICON_SIZE + ICON_GAP + textW : ICON_SIZE;
        float w = inner + 2f * pad - cut + 2f * t.get(Tokens.BORDER_WIDTH);
        if (w != appliedWidth) {
            appliedWidth = w;
            getConstraints().setWidth(new PixelConstraint(w));
        }
    }
}
