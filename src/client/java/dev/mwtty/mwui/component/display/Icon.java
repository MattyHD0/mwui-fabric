package dev.mwtty.mwui.component.display;

import com.mojang.blaze3d.platform.NativeImage;
import dev.mwtty.mwui.core.Animator;
import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.icon.IconSet;
import dev.mwtty.mwui.icon.SvgShape;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Token;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.constraints.AdditiveConstraint;
import gg.essential.elementa.constraints.CenterConstraint;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.renderer.ElementaExtractor;
import gg.essential.universal.render.UGpuSampler;
import gg.essential.universal.utils.ReleasedDynamicTexture;

import java.awt.Color;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/** Filled glyph tinted with a theme colour. Drawn from an SVG at the exact size in physical pixels, so it is sharp at any size and GUI scale. */
public class Icon extends MWComponent {
    /** Each one is an SVG in the {@link IconSet} of the theme. */
    public enum Glyph {
        CHECK, CROSS, PLUS, MINUS, CHEVRON_DOWN, CHEVRON_UP, CHEVRON_LEFT, CHEVRON_RIGHT, SEARCH, INFO, GEAR, WARNING;

        /** The file of this glyph in an {@link IconSet}, without extension. */
        public String fileName() { return name().toLowerCase(Locale.ROOT); }
    }

    private record MaskKey(SvgShape shape, int pixels) {}

    /** One white mask per shape and size in pixels; its alpha is the coverage, tinted with the icon's colour when drawn. */
    private static final Map<MaskKey, ReleasedDynamicTexture> MASKS = new HashMap<>();
    private static UGpuSampler sampler;

    private Glyph glyph;
    private Function<Theme, Color> colorFn = t -> t.get(Tokens.TEXT);
    private IconSet set = IconSet.MODERN;
    private final float size;

    public Icon(Glyph glyph) { this(glyph, 8f); }

    /** {@code size} is the width and height in GUI pixels. */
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

    /** Centers it on the text it goes with: capitals are half a pixel above the middle of their line. */
    public Icon besideText() {
        getConstraints().setY(new AdditiveConstraint(new CenterConstraint(), new PixelConstraint(-0.5f)));
        return this;
    }

    @Override
    protected void restyle(Theme t, boolean animate) {
        set = t.get(Tokens.ICONS);
        Animator.color(this, colorFn.apply(t), t, animate);
    }

    @Override
    public void extractComponent(ElementaExtractor ex) {
        super.extractComponent(ex);
        Color c = getColor();
        float scale = ex.getGuiScale();
        int pixels = Math.round(size * scale);
        if (c.getAlpha() == 0 || pixels <= 0) return;
        if (sampler == null) {
            sampler = UGpuSampler.Companion.get(UGpuSampler.AddressMode.CLAMP_TO_EDGE, UGpuSampler.AddressMode.CLAMP_TO_EDGE,
                UGpuSampler.FilterMode.NEAREST, UGpuSampler.FilterMode.NEAREST, false);
        }
        SvgShape shape = set.shape(glyph.fileName());
        int drawn = shape.drawnSize(pixels), inset = Math.floorDiv(pixels - drawn, 2);
        var mask = MASKS.computeIfAbsent(new MaskKey(shape, drawn), Icon::makeMask);
        int left = Math.round(getLeft() * scale) + inset, top = Math.round(getTop() * scale) + inset;
        ex.blit(left, top, left + drawn, top + drawn, 0f, 0f, 1f, 1f, mask.getGpuTextureView(), sampler, true, false, c);
    }

    private static ReleasedDynamicTexture makeMask(MaskKey key) {
        int pixels = key.pixels;
        float[] coverage = key.shape.coverage(pixels);
        NativeImage img = new NativeImage(pixels, pixels, false);
        for (int i = 0; i < coverage.length; i++) {
            img.setPixel(i % pixels, i / pixels, (Math.round(coverage[i] * 255f) << 24) | 0xFFFFFF);
        }
        ReleasedDynamicTexture tex = new ReleasedDynamicTexture(img);
        tex.uploadTexture();
        return tex;
    }
}
