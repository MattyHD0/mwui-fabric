package dev.mwtty.mwui.font;

import gg.essential.elementa.UIComponent;
import gg.essential.elementa.constraints.ConstraintType;
import gg.essential.elementa.constraints.resolution.ConstraintVisitor;
import gg.essential.elementa.font.DefaultFonts;
import gg.essential.elementa.font.FontProvider;
import gg.essential.elementa.renderer.ElementaExtractor;
import gg.essential.universal.UGraphics;
import gg.essential.universal.UMatrixStack;
import gg.essential.universal.render.UGpuSampler;
import gg.essential.universal.render.URenderPipeline;
import gg.essential.universal.shader.BlendState;
import gg.essential.universal.vertex.UVertexConsumer;
import kotlin.Pair;
import kotlin.Unit;
import org.slf4j.LoggerFactory;

import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Draws text with font files, at the exact size in physical pixels, so it is sharp at any GUI scale. It has the line
 * metrics of the font of Minecraft, which also supplies the characters that no file has.
 */
final class SmoothFont implements FontProvider {
    /** Sizes kept at once. Resizing a HUD element goes through many. */
    private static final int MAX_SIZES = 12;
    private static final long UNUSED_NANOS = 2_000_000_000L;
    private static final String FORMATS = "0123456789abcdefklmnor";
    private static final int[] FORMAT_COLORS = {
        0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
        0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF};

    /** A character: from one of the files, or from the font of Minecraft when {@code face} is null. */
    private record Mapped(FontFace face, int glyph, float advance) {}

    private record Quad(GlyphAtlas.Glyph glyph, int x, int y, float slant, Color color) {}

    private static URenderPipeline pipeline;
    private static UGpuSampler sampler;

    /** Opened in order, when a character needs them. */
    private final List<String> pending;
    private final List<FontFace> faces = new ArrayList<>();
    private final Map<Integer, Mapped> characters = new HashMap<>();
    private final Map<Float, GlyphAtlas> atlases = new HashMap<>();
    /** What §k can show instead of a character, by its width in quarters of a GUI pixel. */
    private final Map<Integer, List<Mapped>> similar = new HashMap<>();
    private final FontProvider vanilla = DefaultFonts.getVANILLA_FONT_RENDERER();

    private SmoothFont(List<String> sources) { pending = new ArrayList<>(sources); }

    /** Null when none of the sources can be used. */
    static SmoothFont load(List<String> sources) {
        SmoothFont font = new SmoothFont(sources);
        try {
            if (font.openNext()) return font;
            LoggerFactory.getLogger("mwui").info("None of the fonts {} is installed, using the one of Minecraft", sources);
        } catch (RuntimeException | LinkageError e) {
            LoggerFactory.getLogger("mwui").warn("Could not load the fonts {}, using the one of Minecraft", sources, e);
        }
        return null;
    }

    private boolean openNext() {
        while (!pending.isEmpty()) {
            FontFace face = FontFace.open(pending.removeFirst());
            if (face == null) continue;
            faces.add(face);
            return true;
        }
        return false;
    }

    private Mapped map(int codepoint) {
        Mapped known = characters.get(codepoint);
        if (known != null) return known;
        Mapped mapped = null;
        for (int i = 0; mapped == null && (i < faces.size() || openNext()); i++) {
            int glyph = faces.get(i).glyph(codepoint);
            if (glyph != 0) mapped = new Mapped(faces.get(i), glyph, faces.get(i).advance(glyph));
        }
        if (mapped == null) mapped = new Mapped(null, 0, vanilla.getStringWidth(Character.toString(codepoint), 10f));
        characters.put(codepoint, mapped);
        return mapped;
    }

    /**
     * A random character about as wide as {@code m}, for §k. Only from ordinary text, whose glyphs are already in the
     * atlas: a new one in each frame would mean an upload in each frame.
     */
    private Mapped scramble(Mapped m, Random random) {
        List<Mapped> options = similar.computeIfAbsent(Math.round(m.advance * 4f), width -> {
            List<Mapped> all = new ArrayList<>(), close = new ArrayList<>();
            for (int c = '!'; c <= '~'; c++) {
                Mapped other = map(c);
                if (other.face == faces.getFirst()) all.add(other);
            }
            for (float reach = 0.5f; close.size() < Math.min(6, all.size()); reach += 0.5f) {
                close.clear();
                for (Mapped other : all) if (Math.abs(other.advance - width / 4f) <= reach) close.add(other);
            }
            return close;
        });
        return options.isEmpty() ? m : options.get(random.nextInt(options.size()));
    }

    /** Whether a formatting code (§ and a letter) starts at {@code i}. */
    private static boolean isFormat(String s, int i) {
        return s.charAt(i) == '\u00a7' && i + 1 < s.length() && FORMATS.indexOf(Character.toLowerCase(s.charAt(i + 1))) >= 0;
    }

    @Override
    public float getStringWidth(String string, float pointSize) {
        float width = 0f;
        for (int i = 0; i < string.length(); ) {
            if (isFormat(string, i)) {
                i += 2;
                continue;
            }
            int c = string.codePointAt(i);
            width += map(c).advance;
            i += Character.charCount(c);
        }
        return width * pointSize / 10f;
    }

    @Override
    public float getStringHeight(String string, float pointSize) { return vanilla.getStringHeight(string, pointSize); }

    @Override public float getBaseLineHeight() { return vanilla.getBaseLineHeight(); }
    @Override public float getBelowLineHeight() { return vanilla.getBelowLineHeight(); }
    @Override public float getShadowHeight() { return vanilla.getShadowHeight(); }

    /** {@code x} and {@code y} are physical pixels, and {@code scale} the physical pixels in a pixel of the font. */
    @Override
    public void extract(ElementaExtractor ex, String string, Color color, int x, int y, float scale, boolean shadow, Color shadowColor) {
        if (string.isEmpty() || color.getAlpha() == 0 || scale <= 0f) return;
        long seed = ThreadLocalRandom.current().nextLong(); // the shadow of a random character is its own
        if (shadow) {
            Color dark = shadowColor != null ? shadowColor
                : new Color(color.getRed() / 4, color.getGreen() / 4, color.getBlue() / 4, color.getAlpha());
            int offset = Math.max(1, Math.round(scale));
            draw(ex, string, dark, x + offset, y + offset, scale, true, seed);
        }
        draw(ex, string, color, x, y, scale, false, seed);
    }

    private void draw(ElementaExtractor ex, String s, Color base, int x, int y, float scale, boolean isShadow, long seed) {
        Random random = new Random(seed);
        GlyphAtlas atlas = atlas(scale);
        int baseline = y + Math.round(FontFace.CAP_HEIGHT * scale), stroke = Math.max(1, Math.round(scale));
        Map<GlyphAtlas.Page, List<Quad>> quads = new LinkedHashMap<>();
        Color color = base;
        boolean bold = false, italic = false, underline = false, strike = false, obfuscated = false;
        float pen = x;
        for (int i = 0; i < s.length(); ) {
            if (isFormat(s, i)) {
                char f = Character.toLowerCase(s.charAt(i + 1));
                int index = FORMATS.indexOf(f);
                if (index < FORMAT_COLORS.length || f == 'r') {
                    bold = italic = underline = strike = obfuscated = false;
                    color = f == 'r' ? base : formatColor(FORMAT_COLORS[index], base.getAlpha(), isShadow);
                }
                bold |= f == 'l';
                italic |= f == 'o';
                underline |= f == 'n';
                strike |= f == 'm';
                obfuscated |= f == 'k';
                i += 2;
                continue;
            }
            int c = s.codePointAt(i);
            Mapped m = map(c);
            float next = pen + m.advance * scale;
            if (m.face == null) {
                vanilla.extract(ex, (obfuscated ? "\u00a7k" : "") + Character.toString(c), color, Math.round(pen), y, scale, false, null);
            } else {
                // position in whole parts of a pixel, and the pixel it falls in
                Mapped shown = obfuscated && !Character.isWhitespace(c) ? scramble(m, random) : m;
                float start = pen + (m.advance - shown.advance) / 2f * scale; // centred, the text around it does not move
                int at = Math.round(start * atlas.shifts), left = Math.floorDiv(at, atlas.shifts);
                GlyphAtlas.Glyph g = atlas.get(shown.face, shown.glyph, Math.floorMod(at, atlas.shifts));
                if (g != null) {
                    List<Quad> page = quads.computeIfAbsent(g.page(), p -> new ArrayList<>());
                    float slant = italic ? 0.2f : 0f;
                    page.add(new Quad(g, left + g.left(), baseline - g.top(), slant, color));
                    if (bold) page.add(new Quad(g, left + g.left() + Math.max(1, stroke / 2), baseline - g.top(), slant, color));
                }
            }
            int from = Math.round(pen), to = Math.round(next);
            if (underline && to > from) ex.fill(from, baseline + stroke, to, baseline + 2 * stroke, color);
            if (strike && to > from) ex.fill(from, baseline - 3 * stroke, to, baseline - 2 * stroke, color);
            pen = next;
            i += Character.charCount(c);
        }
        quads.forEach((page, list) -> drawPage(ex, page, list, baseline));
    }

    private static Color formatColor(int rgb, int alpha, boolean isShadow) {
        if (isShadow) rgb = (rgb & 0xFCFCFC) >> 2;
        return new Color(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, alpha);
    }

    /** All the glyphs of a text in one element: Elementa compares each element with the others on screen to sort them. */
    private static void drawPage(ElementaExtractor ex, GlyphAtlas.Page page, List<Quad> quads, int baseline) {
        int l = Integer.MAX_VALUE, t = Integer.MAX_VALUE, r = Integer.MIN_VALUE, b = Integer.MIN_VALUE;
        for (Quad q : quads) {
            int lean = (int) Math.ceil(q.slant * q.glyph.height());
            l = Math.min(l, q.x - lean);
            t = Math.min(t, q.y);
            r = Math.max(r, q.x + q.glyph.width() + lean);
            b = Math.max(b, q.y + q.glyph.height());
        }
        if (pipeline == null) {
            URenderPipeline.Builder builder = URenderPipeline.Companion.builderWithDefaultShader("mwui:smooth_font",
                UGraphics.DrawMode.QUADS, UGraphics.CommonVertexFormats.POSITION_TEXTURE_COLOR);
            builder.setBlendState(BlendState.ALPHA);
            pipeline = builder.build();
            sampler = UGpuSampler.Companion.get(UGpuSampler.AddressMode.CLAMP_TO_EDGE, UGpuSampler.AddressMode.CLAMP_TO_EDGE,
                UGpuSampler.FilterMode.NEAREST, UGpuSampler.FilterMode.NEAREST, false);
        }
        ex.custom(l, t, r, b, pipeline, List.of(new Pair<>(page.texture().getGpuTextureView(), sampler)), quads.size() * 4,
            (buffer, u, v) -> {
                for (Quad q : quads) {
                    GlyphAtlas.Glyph g = q.glyph;
                    float top = q.slant * (baseline - q.y), bottom = q.slant * (baseline - q.y - g.height());
                    int x2 = q.x + g.width(), y2 = q.y + g.height();
                    double s = page.size, u1 = g.x() / s, v1 = g.y() / s, u2 = (g.x() + g.width()) / s, v2 = (g.y() + g.height()) / s;
                    vertex(buffer, q.x + top, q.y, u1, v1, q.color);
                    vertex(buffer, q.x + bottom, y2, u1, v2, q.color);
                    vertex(buffer, x2 + bottom, y2, u2, v2, q.color);
                    vertex(buffer, x2 + top, q.y, u2, v1, q.color);
                }
                return Unit.INSTANCE;
            });
    }

    private static void vertex(UVertexConsumer buffer, double x, double y, double u, double v, Color c) {
        buffer.pos(UMatrixStack.UNIT, x, y, 0.0).tex(u, v).color(c.getRed(), c.getGreen(), c.getBlue(), c.getAlpha()).endVertex();
    }

    private GlyphAtlas atlas(float scale) {
        float size = Math.max(0.25f, Math.round(scale * 32f) / 32f);
        long now = System.nanoTime();
        GlyphAtlas atlas = atlases.get(size);
        if (atlas == null) {
            if (atlases.size() >= MAX_SIZES) atlases.values().removeIf(a -> now - a.lastUsed > UNUSED_NANOS);
            atlas = new GlyphAtlas(size);
            atlas.prepare(faces.getFirst());
            atlases.put(size, atlas);
        }
        atlas.lastUsed = now;
        return atlas;
    }

    /** Only for Minecraft versions older than the ones MWUI supports, where Elementa draws without an extractor. */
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
