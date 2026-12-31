package dev.mwtty.mwui.font;

import gg.essential.elementa.UIComponent;
import gg.essential.elementa.constraints.ConstraintType;
import gg.essential.elementa.constraints.resolution.ConstraintVisitor;
import gg.essential.elementa.font.DefaultFonts;
import gg.essential.elementa.font.FontProvider;
import gg.essential.elementa.renderer.ElementaExtractor;
import gg.essential.elementa.renderer.ImmediateElementaExtractor;
import gg.essential.universal.UMatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.navigation.ScreenRectangle;

import java.awt.Color;

/**
 * The font of Minecraft, measured by what it draws. Elementa draws each of its texts into a space as wide as
 * {@link Font#width(String)} says, but mods that replace text (such as SkyOcean) change what is drawn and not that width:
 * what did not fit was cut off, and showed up inside other texts.
 */
final class MinecraftFont implements FontProvider {
    static final MinecraftFont INSTANCE = new MinecraftFont();
    /** Without the formatting of the text before it, which could make it wider. */
    private static final String END = "\u00a7r.";
    /**
     * Drawn before each text, which starts as much to the left. Elementa draws all of them into one image, next to each
     * other, and bold letters reach a bit further left than where they start: into the text before, which then showed a
     * thin line at its right. A space draws nothing.
     */
    private static final String MARGIN = " ";

    private final FontProvider vanilla = DefaultFonts.getVANILLA_FONT_RENDERER();

    private MinecraftFont() {}

    @Override
    public float getStringWidth(String string, float pointSize) {
        float width = vanilla.getStringWidth(string, pointSize);
        return string.isEmpty() ? width : Math.max(width, drawnRight(string + END) - drawnRight(END));
    }

    /**
     * The bounds of a letter are those of its cell, wider than what it takes up: {@code [} takes 4 pixels of a cell of 8.
     * With the same letter after the text, what both have beyond that cancels out and what is left is what the text takes.
     */
    private static float drawnRight(String string) {
        ScreenRectangle drawn = Minecraft.getInstance().font.prepareText(string, 0f, 0f, -1, false, 0).bounds();
        return drawn == null ? 0f : drawn.right();
    }

    @Override
    public void extract(ElementaExtractor ex, String string, Color color, int x, int y, float scale, boolean shadow, Color shadowColor) {
        float extra = getStringWidth(string, 10f) - vanilla.getStringWidth(string, 10f);
        // The immediate extractor draws straight, without an image
        if (ex instanceof ImmediateElementaExtractor) {
            vanilla.extract(ex, string, color, x, y, scale, shadow, shadowColor);
            return;
        }
        // Elementa sizes the space by the width of Minecraft alone
        ElementaExtractor roomy = extra <= 0f ? ex : new WiderSpecialExtractor(ex, (int) Math.ceil(extra * scale));
        int margin = Math.round(vanilla.getStringWidth(MARGIN, 10f) * scale);
        vanilla.extract(roomy, MARGIN + string, color, x - margin, y, scale, shadow, shadowColor);
    }

    @Override public float getStringHeight(String string, float pointSize) { return vanilla.getStringHeight(string, pointSize); }
    @Override public float getBaseLineHeight() { return vanilla.getBaseLineHeight(); }
    @Override public float getBelowLineHeight() { return vanilla.getBelowLineHeight(); }
    @Override public float getShadowHeight() { return vanilla.getShadowHeight(); }

    @Override
    public void drawString(UMatrixStack matrices, String string, Color color, float x, float y, float pointSize, float scale,
                           boolean shadow, Color shadowColor) {
        vanilla.drawString(matrices, string, color, x, y, pointSize, scale, shadow, shadowColor);
    }

    // ---- a constraint for Elementa, but one that never changes ----

    @Override public FontProvider getCachedValue() { return this; }
    @Override public void setCachedValue(FontProvider value) {}
    @Override public boolean getRecalculate() { return false; }
    @Override public void setRecalculate(boolean recalculate) {}
    @Override public UIComponent getConstrainTo() { return null; }
    @Override public void setConstrainTo(UIComponent component) {}
    @Override public void visitImpl(ConstraintVisitor visitor, ConstraintType type) {}
}
