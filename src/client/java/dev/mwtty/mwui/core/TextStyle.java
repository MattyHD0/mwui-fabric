package dev.mwtty.mwui.core;

import dev.mwtty.mwui.font.FontFamily;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.UIConstraints;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.font.DefaultFonts;
import gg.essential.elementa.font.FontProvider;

/** Gives an Elementa text component the font and the size of the theme. */
public final class TextStyle {
    private final UIComponent text;
    /**
     * While a component is animated (its colour, when the theme changes) Elementa replaces its constraints with a copy,
     * but its text components only watch the ones they were created with: a font set in the copy alone would be drawn
     * with the width of the previous one.
     */
    private final UIConstraints original;

    /** Create it together with the component. */
    public TextStyle(UIComponent text) {
        this.text = text;
        original = text.getConstraints();
    }

    /** @param scale multiplies the font scale of the theme */
    public void apply(Theme t, float scale) { apply(t, scale, t.get(Tokens.FONT)); }

    /** With another font than the one of the theme, such as its {@link #displayFont}. */
    public void apply(Theme t, float scale, FontFamily family) {
        FontProvider font = family.provider();
        float size = scale * t.get(Tokens.FONT_SCALE);
        UIConstraints current = text.getConstraints();
        if (current != original) apply(current, font, size);
        apply(original, font, size); // last: whoever watches it reads the current ones
    }

    /** The font of titles and buttons. */
    public static FontFamily displayFont(Theme t) { return t.get(t.has(Tokens.FONT_DISPLAY) ? Tokens.FONT_DISPLAY : Tokens.FONT); }

    private static void apply(UIConstraints constraints, FontProvider font, float size) {
        constraints.setFontProvider(font);
        // the font of Minecraft is made of pixels, which would be uneven at any other size
        boolean pixels = font == DefaultFonts.getVANILLA_FONT_RENDERER();
        constraints.setTextScale(pixels ? new PixelConstraint(size) : new ExactTextScale(size));
    }
}
