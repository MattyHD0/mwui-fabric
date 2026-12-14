package dev.mwtty.mwui.core;

import gg.essential.elementa.UIComponent;
import com.mojang.blaze3d.platform.NativeImage;
import gg.essential.elementa.renderer.ElementaExtractor;
import gg.essential.universal.render.UGpuSampler;
import gg.essential.universal.utils.ReleasedDynamicTexture;

import java.awt.Color;
import java.util.HashMap;
import java.util.Map;

/**
 * Anti-aliased rounded rectangle drawn with plain alpha fills.
 *
 * <p>Elementa's own {@code UIRoundedRectangle} draws corners with a shader whose edge pixels come out darker
 * than they should (visible as grey dots on light borders). Here every edge pixel is an ordinary fill whose
 * alpha is the pixel's coverage, so it composites exactly like any other translucent colour. Work is
 * done in physical pixels (GUI units times the GUI scale), like Elementa's renderer.
 */
public class PixelRoundedRect extends UIComponent {
    private static final Map<Integer, float[][]> COVERAGE = new HashMap<>();
    /** One white corner mask per radius; its alpha is the coverage, tinted with the box colour when drawn. */
    private static final Map<Integer, ReleasedDynamicTexture> CORNERS = new HashMap<>();
    private static UGpuSampler sampler;
    private static boolean textureFailed;

    private float radius;

    public PixelRoundedRect setRadius(float guiRadius) {
        this.radius = guiRadius;
        return this;
    }

    @Override
    public void extractComponent(ElementaExtractor ex) {
        doFills(ex);
    }

    private void doFills(ElementaExtractor ex) {
        if (!textureFailed) {
            try {
                if (drawTextured(ex)) return;
            } catch (RuntimeException | LinkageError e) {
                textureFailed = true;
                e.printStackTrace();
            }
        }
        drawPerPixel(ex);
    }

    /** 3 fills + 4 blits of a cached corner mask, however large the radius. */
    private boolean drawTextured(ElementaExtractor ex) {
        Color c = getColor();
        if (c.getAlpha() == 0) return true;
        float scale = ex.getGuiScale();
        int l = Math.round(getLeft() * scale), t = Math.round(getTop() * scale);
        int r = Math.round(getRight() * scale), b = Math.round(getBottom() * scale);
        int w = r - l, h = b - t;
        if (w <= 0 || h <= 0) return true;
        int rad = Math.max(0, Math.min(Math.round(radius * scale), Math.min(w, h) / 2));
        if (rad == 0) {
            fill(ex, l, t, r, b, c);
            return true;
        }
        ReleasedDynamicTexture tex = CORNERS.computeIfAbsent(rad, PixelRoundedRect::makeCorner);
        if (sampler == null) {
            sampler = UGpuSampler.Companion.get(UGpuSampler.AddressMode.CLAMP_TO_EDGE, UGpuSampler.AddressMode.CLAMP_TO_EDGE,
                UGpuSampler.FilterMode.NEAREST, UGpuSampler.FilterMode.NEAREST, false);
        }
        fill(ex, l, t + rad, r, b - rad, c);          // middle band
        fill(ex, l + rad, t, r - rad, t + rad, c);    // top strip between the corners
        fill(ex, l + rad, b - rad, r - rad, b, c);    // bottom strip
        var view = tex.getGpuTextureView();
        ex.blit(l, t, l + rad, t + rad, 0f, 0f, 1f, 1f, view, sampler, true, false, c);
        ex.blit(r - rad, t, r, t + rad, 1f, 0f, 0f, 1f, view, sampler, true, false, c);
        ex.blit(l, b - rad, l + rad, b, 0f, 1f, 1f, 0f, view, sampler, true, false, c);
        ex.blit(r - rad, b - rad, r, b, 1f, 1f, 0f, 0f, view, sampler, true, false, c);
        return true;
    }

    private static ReleasedDynamicTexture makeCorner(int rad) {
        float[][] cov = coverage(rad);
        NativeImage img = new NativeImage(rad, rad, false);
        for (int j = 0; j < rad; j++) {
            for (int i = 0; i < rad; i++) {
                int a = Math.round(cov[j][i] * 255f);
                img.setPixel(i, j, (a << 24) | 0xFFFFFF);
            }
        }
        ReleasedDynamicTexture tex = new ReleasedDynamicTexture(img);
        tex.uploadTexture();
        return tex;
    }

    private void drawPerPixel(ElementaExtractor ex) {
        Color c = getColor();
        if (c.getAlpha() == 0) return;
        float scale = ex.getGuiScale();
        int l = Math.round(getLeft() * scale), t = Math.round(getTop() * scale);
        int r = Math.round(getRight() * scale), b = Math.round(getBottom() * scale);
        int w = r - l, h = b - t;
        if (w <= 0 || h <= 0) return;
        int rad = Math.max(0, Math.min(Math.round(radius * scale), Math.min(w, h) / 2));
        if (rad == 0) {
            fill(ex, l, t, r, b, c);
            return;
        }
        float[][] cov = coverage(rad);
        // straight middle band
        fill(ex, l, t + rad, r, b - rad, c);
        for (int j = 0; j < rad; j++) {
            float[] row = cov[j];
            int solidStart = rad; // first fully covered column in this row
            for (int i = 0; i < rad; i++) {
                if (row[i] >= 0.999f) {
                    solidStart = i;
                    break;
                }
            }
            int yTop = t + j, yBottom = b - 1 - j;
            fill(ex, l + solidStart, yTop, r - solidStart, yTop + 1, c);
            fill(ex, l + solidStart, yBottom, r - solidStart, yBottom + 1, c);
            for (int i = 0; i < solidStart; i++) {
                float a = row[i];
                if (a <= 0.003f) continue;
                Color edge = new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.round(c.getAlpha() * a));
                fill(ex, l + i, yTop, l + i + 1, yTop + 1, edge);
                fill(ex, r - 1 - i, yTop, r - i, yTop + 1, edge);
                fill(ex, l + i, yBottom, l + i + 1, yBottom + 1, edge);
                fill(ex, r - 1 - i, yBottom, r - i, yBottom + 1, edge);
            }
        }
    }

    private static void fill(ElementaExtractor ex, int l, int t, int r, int b, Color c) {
        ex.fill(l, t, r, b, c);
    }

    /** coverage[j][i] for the pixel i columns / j rows in from the corner of a circle of the given radius. */
    private static float[][] coverage(int rad) {
        return COVERAGE.computeIfAbsent(rad, k -> {
            float[][] cov = new float[k][k];
            for (int j = 0; j < k; j++) {
                for (int i = 0; i < k; i++) {
                    double dx = k - i - 0.5, dy = k - j - 0.5;
                    double d = Math.sqrt(dx * dx + dy * dy);
                    cov[j][i] = (float) Math.max(0.0, Math.min(1.0, k - d + 0.5));
                }
            }
            return cov;
        });
    }
}
