package dev.mwtty.mwui.font;

import net.minecraft.client.gui.font.providers.FreeTypeUtil;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.freetype.FT_Bitmap;
import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FT_GlyphSlot;
import org.lwjgl.util.freetype.FreeType;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;

/** One font file, read with the FreeType library that Minecraft includes. Stays open until the game closes. */
final class FontFace {
    /** Height of the capitals in the font of Minecraft. Every font is scaled to it, so that all of them fit the same controls. */
    static final float CAP_HEIGHT = 7f;

    /** FT_LOAD_TARGET_LIGHT, which the LWJGL of Minecraft 26.2 does not have. */
    private static final int LOAD_TARGET_LIGHT = (FreeType.FT_RENDER_MODE_LIGHT & 15) << 16;

    /** Coverage of a glyph (0 to 255), and where it goes relative to the pen: {@code top} is upwards from the baseline. */
    record Bitmap(int width, int height, int left, int top, byte[] coverage) {}

    private final FT_Face face;
    /** Pixels per em at which the capitals are {@link #CAP_HEIGHT} tall. */
    private final float em;
    private final Map<Integer, Float> advances = new HashMap<>();

    private FontFace(FT_Face face) {
        this.face = face;
        float unitsPerEm = face.units_per_EM() & 0xFFFF;
        float capital = 0f;
        int h = glyph('H');
        if (h != 0 && FreeType.FT_Load_Glyph(face, h, FreeType.FT_LOAD_NO_SCALE) == 0) capital = face.glyph().metrics().height() / unitsPerEm;
        em = CAP_HEIGHT / (capital > 0.3f && capital < 1.5f ? capital : 0.7f);
    }

    /** Null when the source does not exist or is not a usable font. */
    static FontFace open(String source) {
        byte[] data = FontFiles.read(source);
        if (data == null) return null;
        ByteBuffer memory = MemoryUtil.memAlloc(data.length).put(data).flip(); // FreeType reads from it as long as the face is open
        synchronized (FreeTypeUtil.LIBRARY_LOCK) {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                PointerBuffer pointer = stack.mallocPointer(1);
                int error = FreeType.FT_New_Memory_Face(FreeTypeUtil.getLibrary(), memory, 0, pointer);
                if (error == 0) {
                    FT_Face face = FT_Face.create(pointer.get(0));
                    if (FreeType.FT_IS_SCALABLE(face)) return new FontFace(face);
                    FreeType.FT_Done_Face(face);
                }
                LoggerFactory.getLogger("mwui").warn("{} is not a usable font (FreeType error {})", source, error);
            }
        }
        MemoryUtil.memFree(memory);
        return null;
    }

    /** Index of the glyph of a character, 0 when the font does not have it. */
    int glyph(int codepoint) {
        synchronized (FreeTypeUtil.LIBRARY_LOCK) {
            return FreeType.FT_Get_Char_Index(face, codepoint);
        }
    }

    /** How far the pen moves after a glyph, in GUI pixels. The same at every size, so that the layout does not depend on the GUI scale. */
    float advance(int glyph) {
        return advances.computeIfAbsent(glyph, g -> {
            synchronized (FreeTypeUtil.LIBRARY_LOCK) {
                if (FreeType.FT_Load_Glyph(face, g, FreeType.FT_LOAD_NO_SCALE) != 0) return 0f;
                return face.glyph().metrics().horiAdvance() * em / (face.units_per_EM() & 0xFFFF);
            }
        });
    }

    /**
     * Draws a glyph at {@code scale} screen pixels per GUI pixel and {@code shift} pixels to the right (less than one).
     * Null when it has no ink, like a space.
     */
    Bitmap render(int glyph, float scale, float shift) {
        synchronized (FreeTypeUtil.LIBRARY_LOCK) {
            if (FreeType.FT_Set_Char_Size(face, 0, Math.max(64, Math.round(em * scale * 64f)), 72, 72) != 0) return null;
            // light hinting only moves the outline vertically: sharp tops and baselines with the original widths
            if (FreeType.FT_Load_Glyph(face, glyph, LOAD_TARGET_LIGHT | FreeType.FT_LOAD_NO_BITMAP) != 0) return null;
            FT_GlyphSlot slot = face.glyph();
            if (slot.format() != FreeType.FT_GLYPH_FORMAT_OUTLINE) return null;
            FreeType.FT_Outline_Translate(slot.outline(), Math.round(shift * 64f), 0);
            if (FreeType.FT_Render_Glyph(slot, FreeType.FT_RENDER_MODE_NORMAL) != 0) return null;
            FT_Bitmap bitmap = slot.bitmap();
            int w = bitmap.width(), h = bitmap.rows(), pitch = bitmap.pitch();
            if (w == 0 || h == 0) return null;
            ByteBuffer pixels = bitmap.buffer(Math.abs(pitch) * h);
            if (pixels == null) return null;
            byte[] coverage = new byte[w * h];
            for (int y = 0; y < h; y++) pixels.get((pitch >= 0 ? y : h - 1 - y) * Math.abs(pitch), coverage, y * w, w);
            return new Bitmap(w, h, slot.bitmap_left(), slot.bitmap_top(), coverage);
        }
    }
}
