package dev.mwtty.mwui.component.display;

import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Token;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.renderer.ElementaExtractor;

import java.awt.Color;
import java.util.function.Function;

/** Small pixel-art glyph (7x7 grid) tinted with a theme colour; sharp at any GUI scale. */
public class Icon extends MWComponent {
    public enum Glyph {
        CHECK("0000000", "0000001", "0000010", "1000100", "0101000", "0010000", "0000000"),
        CROSS("1000001", "0100010", "0010100", "0001000", "0010100", "0100010", "1000001"),
        PLUS("0001000", "0001000", "0001000", "1111111", "0001000", "0001000", "0001000"),
        MINUS("0000000", "0000000", "0000000", "1111111", "0000000", "0000000", "0000000"),
        CHEVRON_DOWN("0000000", "0000000", "1000001", "0100010", "0010100", "0001000", "0000000"),
        CHEVRON_UP("0000000", "0001000", "0010100", "0100010", "1000001", "0000000", "0000000"),
        CHEVRON_LEFT("0000100", "0001000", "0010000", "0100000", "0010000", "0001000", "0000100"),
        CHEVRON_RIGHT("0010000", "0001000", "0000100", "0000010", "0000100", "0001000", "0010000"),
        SEARCH("0111000", "1000100", "1000100", "1000100", "0111110", "0000110", "0000011"),
        INFO("0001000", "0000000", "0011000", "0001000", "0001000", "0001000", "0011100"),
        WARNING("0001000", "0001000", "0001000", "0001000", "0001000", "0000000", "0001000");

        final String[] rows;
        Glyph(String... rows) { this.rows = rows; }
    }

    public static final int GRID = 7;

    private Glyph glyph;
    private Function<Theme, Color> colorFn = t -> t.get(Tokens.TEXT);
    private Color color = Color.WHITE;
    private final float size;

    public Icon(Glyph glyph) { this(glyph, 7f); }

    /** {@code size} is in GUI pixels; multiples of 7 stay perfectly crisp at every scale. */
    public Icon(Glyph glyph, float size) {
        this.glyph = glyph;
        this.size = size;
        getConstraints().setWidth(new PixelConstraint(size));
        getConstraints().setHeight(new PixelConstraint(size));
    }

    public Icon glyph(Glyph glyph) { this.glyph = glyph; return this; }

    public Icon color(Token<Color> token) { return color(t -> t.get(token)); }

    public Icon color(Function<Theme, Color> provider) {
        this.colorFn = provider;
        refresh(false);
        return this;
    }

    @Override
    protected void restyle(Theme t, boolean animate) { color = colorFn.apply(t); }

    @Override
    public void extractComponent(ElementaExtractor ex) {
        super.extractComponent(ex);
        float scale = ex.getGuiScale();
        int cell = Math.max(1, Math.round(size / GRID * scale));
        int total = cell * GRID;
        int left = Math.round(getLeft() * scale) + (Math.round(size * scale) - total) / 2;
        int top = Math.round(getTop() * scale) + (Math.round(size * scale) - total) / 2;
        float fade = dev.mwtty.mwui.component.feedback.OverlayBox.fadeOf(this);
        Color shown = fade >= 1f ? color : new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.round(color.getAlpha() * fade));
        for (int y = 0; y < GRID; y++) {
            String row = glyph.rows[y];
            int x = 0;
            while (x < GRID) {
                if (row.charAt(x) != '1') { x++; continue; }
                int start = x;
                while (x < GRID && row.charAt(x) == '1') x++;
                ex.fill(left + start * cell, top + y * cell, left + x * cell, top + (y + 1) * cell, shown);
            }
        }
    }
}
