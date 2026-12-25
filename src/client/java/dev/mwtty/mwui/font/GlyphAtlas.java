package dev.mwtty.mwui.font;

import com.mojang.blaze3d.platform.NativeImage;
import gg.essential.universal.utils.ReleasedDynamicTexture;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The glyphs of a font at one size, packed in textures. */
final class GlyphAtlas {
    /** Up to this many pixels per GUI pixel, glyphs are drawn at quarters of a pixel, or the space between letters would look uneven. */
    private static final float SUBPIXEL_LIMIT = 4f;

    record Glyph(Page page, int x, int y, int width, int height, int left, int top) {}

    private record Key(FontFace face, int glyph, int shift) {}

    /** White with the coverage as alpha. */
    static final class Page {
        final int size;
        private final byte[] coverage;
        private int x = 1, y = 1, rowHeight;
        private ReleasedDynamicTexture texture;

        Page(int size) {
            this.size = size;
            coverage = new byte[size * size];
        }

        private Glyph add(FontFace.Bitmap b) {
            if (x + b.width() + 1 > size) {
                x = 1;
                y += rowHeight + 1;
                rowHeight = 0;
            }
            if (x + b.width() + 1 > size || y + b.height() + 1 > size) return null;
            for (int row = 0; row < b.height(); row++) {
                System.arraycopy(b.coverage(), row * b.width(), coverage, (y + row) * size + x, b.width());
            }
            Glyph g = new Glyph(this, x, y, b.width(), b.height(), b.left(), b.top());
            x += b.width() + 1;
            rowHeight = Math.max(rowHeight, b.height());
            texture = null;
            return g;
        }

        /**
         * A new texture after glyphs were added: text drawn earlier in the frame still uses the old one, which frees
         * itself once nothing refers to it.
         */
        ReleasedDynamicTexture texture() {
            if (texture != null) return texture;
            NativeImage img = new NativeImage(size, size, false);
            for (int i = 0; i < coverage.length; i++) img.setPixel(i % size, i / size, (coverage[i] & 0xFF) << 24 | 0xFFFFFF);
            texture = new ReleasedDynamicTexture(img);
            texture.uploadTexture();
            return texture;
        }
    }

    final float scale;
    final int shifts;
    long lastUsed;
    private final List<Page> pages = new ArrayList<>();
    private final Map<Key, Glyph> glyphs = new HashMap<>();

    GlyphAtlas(float scale) {
        this.scale = scale;
        shifts = scale <= SUBPIXEL_LIMIT ? 4 : 1;
    }

    /** Adds the glyphs of ordinary text at once, so that each new word does not need another upload. */
    void prepare(FontFace face) {
        for (int c = '!'; c <= '~'; c++) {
            int glyph = face.glyph(c);
            for (int shift = 0; glyph != 0 && shift < shifts; shift++) get(face, glyph, shift);
        }
    }

    /** {@code shift} counts {@link #shifts} parts of a pixel. Null when the glyph has no ink. */
    Glyph get(FontFace face, int glyph, int shift) {
        Key key = new Key(face, glyph, shift);
        if (glyphs.containsKey(key)) return glyphs.get(key);
        FontFace.Bitmap bitmap = face.render(glyph, scale, shift / (float) shifts);
        Glyph packed = bitmap != null ? pack(bitmap) : null;
        glyphs.put(key, packed);
        return packed;
    }

    private Glyph pack(FontFace.Bitmap bitmap) {
        Glyph g = pages.isEmpty() ? null : pages.getLast().add(bitmap);
        if (g != null) return g;
        int size = 256;
        while (size < Math.max(bitmap.width(), bitmap.height()) + 2 || size < 128f * scale && size < 1024) size *= 2;
        pages.add(new Page(size));
        return pages.getLast().add(bitmap);
    }
}
