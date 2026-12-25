package dev.mwtty.mwui.icon;

import dev.mwtty.mwui.component.display.Icon;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SvgShapeTest {
    private static SvgShape shape(String d) {
        return SvgShape.parse("<svg viewBox=\"0 0 24 24\"><path d=\"" + d + "\"/></svg>");
    }

    @Test
    void coversPartOfAPixel() {
        float[] c = shape("M0 0H18V12H0Z").coverage(2); // 1.5 x 1 pixels
        assertArrayEquals(new float[] {1f, 0.5f, 0f, 0f}, c, 0.001f);
    }

    @Test
    void oppositeDirectionCutsAHole() {
        float[] c = shape("M0 0H24V24H0ZM8 8V16H16V8Z").coverage(3);
        assertArrayEquals(new float[] {1, 1, 1, 1, 0, 1, 1, 1, 1}, c, 0.001f);
    }

    @Test
    void rejectsWhatItCannotDraw() {
        assertThrows(IllegalArgumentException.class, () -> shape("M0 0A5 5 0 0 1 10 10Z"));
        assertThrows(IllegalArgumentException.class, () -> shape("M0 0L5Z"));
    }

    @Test
    void pixelArtKeepsWholePixels() {
        SvgShape dot = SvgShape.parse("<svg viewBox=\"0 0 2 2\" shape-rendering=\"crispEdges\"><path d=\"M0 0H1V1H0Z\"/></svg>");
        assertEquals(6, dot.drawnSize(7)); // 8 would be more than 1/8 larger
        assertEquals(16, dot.drawnSize(15));
        assertEquals(1, dot.drawnSize(1));
        assertEquals(7, shape("M0 0H1V1H0Z").drawnSize(7));
    }

    @Test
    void setsFallBackToModern() {
        assertSame(Theme.empty().get(Tokens.ICONS), IconSet.MODERN);
        assertArrayEquals(IconSet.MODERN.shape("check").coverage(16), new IconSet("/assets/none").shape("check").coverage(16));
        assertThrows(IllegalStateException.class, () -> IconSet.MODERN.shape("nothing"));
    }

    @Test
    void everyGlyphHasAnIcon() {
        for (IconSet set : new IconSet[] {IconSet.MODERN, IconSet.MINECRAFT}) {
            for (Icon.Glyph g : Icon.Glyph.values()) {
                assertNotNull(SvgShape.load(set.folder() + "/" + g.fileName() + ".svg"), set + " has no " + g);
                float sum = 0;
                for (float a : set.shape(g.fileName()).coverage(16)) sum += a;
                assertTrue(sum > 15 && sum < 240, set + " " + g + " covers " + sum + " of 256 pixels");
            }
        }
    }

    @Test
    void minecraftIconsShareTheirPixelSize() {
        for (Icon.Glyph g : Icon.Glyph.values()) {
            for (int size : new int[] {16, 20, 24, 27, 30, 45}) {
                SvgShape shape = IconSet.MINECRAFT.shape(g.fileName());
                int drawn = shape.drawnSize(size);
                assertEquals(size < 21 ? 18 : size < 32 ? 27 : 45, drawn, g + " at " + size);
                for (float a : shape.coverage(drawn)) {
                    assertTrue(a < 0.001f || a > 0.999f, g + " at " + size + ": " + a);
                }
            }
        }
    }

    @Test
    void infoAndGearKeepTheirHoles() {
        assertEquals(0f, IconSet.MODERN.shape("gear").coverage(24)[12 * 24 + 12], 0.001f);
        assertEquals(0f, IconSet.MODERN.shape("info").coverage(24)[14 * 24 + 12], 0.001f);
    }
}
