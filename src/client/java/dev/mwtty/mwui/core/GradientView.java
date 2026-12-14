package dev.mwtty.mwui.core;

import com.mojang.blaze3d.platform.NativeImage;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.renderer.ElementaExtractor;
import gg.essential.universal.render.UGpuSampler;
import gg.essential.universal.utils.ReleasedDynamicTexture;

import java.awt.Color;
import java.util.function.Supplier;

/**
 * Colour-picker gradients drawn without per-colour textures: the hue strip is plain fills, and the
 * saturation/value square and the alpha strip stack tinted copies of two static white alpha ramps
 * (one horizontal, one vertical) over a solid fill. Changing the colour never reallocates anything.
 */
public class GradientView extends UIComponent {
    public enum Kind {
        /** Horizontal rainbow. */
        HUE,
        /** Saturation grows to the right, value falls downwards; the base colour is the pure hue. */
        SATURATION_VALUE,
        /** Horizontal ramp from transparent to the (opaque) base colour over a checkerboard. */
        ALPHA
    }

    private static final int RAMP = 256;
    private static ReleasedDynamicTexture horizontal, vertical;
    private static UGpuSampler sampler;

    private final Kind kind;
    private Supplier<Color> base = () -> Color.RED;

    public GradientView(Kind kind) { this.kind = kind; }

    /** Colour the gradient is built from (the pure hue for SATURATION_VALUE, the opaque colour for ALPHA). */
    public GradientView base(Supplier<Color> base) {
        this.base = base;
        return this;
    }

    private static void ensureTextures() {
        if (horizontal != null) return;
        horizontal = ramp(RAMP, 1);
        vertical = ramp(1, RAMP);
        sampler = UGpuSampler.Companion.get(UGpuSampler.AddressMode.CLAMP_TO_EDGE, UGpuSampler.AddressMode.CLAMP_TO_EDGE,
            UGpuSampler.FilterMode.NEAREST, UGpuSampler.FilterMode.NEAREST, false);
    }

    /** White with alpha rising 0..255 along the long axis. */
    private static ReleasedDynamicTexture ramp(int w, int h) {
        NativeImage img = new NativeImage(w, h, false);
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
                int a = w > h ? i : j;
                img.setPixel(i, j, (a << 24) | 0xFFFFFF);
            }
        }
        ReleasedDynamicTexture tex = new ReleasedDynamicTexture(img);
        tex.uploadTexture();
        return tex;
    }

    private static Color faded(Color c, float fade) {
        return fade >= 1f ? c : new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.round(c.getAlpha() * Math.max(0f, fade)));
    }

    @Override
    public void extractComponent(ElementaExtractor ex) {
        float scale = ex.getGuiScale();
        int l = Math.round(getLeft() * scale), t = Math.round(getTop() * scale);
        int r = Math.round(getRight() * scale), b = Math.round(getBottom() * scale);
        int w = r - l, h = b - t;
        if (w <= 0 || h <= 0) return;
        float fade = dev.mwtty.mwui.component.feedback.OverlayBox.fadeOf(this);
        switch (kind) {
            case HUE -> {
                int step = Math.max(1, Math.round(scale));
                for (int x = l; x < r; x += step) {
                    float hue = (x - l + step / 2f) / w;
                    ex.fill(x, t, Math.min(x + step, r), b, faded(Color.getHSBColor(Math.min(hue, 0.9999f), 1f, 1f), fade));
                }
            }
            case SATURATION_VALUE -> {
                ensureTextures();
                Color c = base.get();
                ex.fill(l, t, r, b, faded(new Color(c.getRed(), c.getGreen(), c.getBlue(), 255), fade));
                ex.blit(l, t, r, b, 1f, 0f, 0f, 1f, horizontal.getGpuTextureView(), sampler, true, false, faded(Color.WHITE, fade));
                ex.blit(l, t, r, b, 0f, 0f, 1f, 1f, vertical.getGpuTextureView(), sampler, true, false, faded(Color.BLACK, fade));
            }
            case ALPHA -> {
                ensureTextures();
                int cell = Math.max(1, h / 2);
                Color light = new Color(0xC8, 0xC8, 0xC8), dark = new Color(0x80, 0x80, 0x80);
                for (int x = l, i = 0; x < r; x += cell, i++) {
                    int x2 = Math.min(x + cell, r);
                    ex.fill(x, t, x2, Math.min(t + cell, b), faded(i % 2 == 0 ? light : dark, fade));
                    ex.fill(x, t + cell, x2, b, faded(i % 2 == 0 ? dark : light, fade));
                }
                Color c = base.get();
                ex.blit(l, t, r, b, 0f, 0f, 1f, 1f, horizontal.getGpuTextureView(), sampler, true, false,
                    faded(new Color(c.getRed(), c.getGreen(), c.getBlue(), 255), fade));
            }
        }
    }
}
