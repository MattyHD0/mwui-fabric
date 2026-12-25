package dev.mwtty.mwui.theme;

import java.awt.Color;

public final class Colors {
    private Colors() {}

    /** 0xRRGGBB, fully opaque. */
    public static Color rgb(int rgb) {
        return new Color((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, 255);
    }

    /** 0xRRGGBB plus alpha in [0,1]. */
    public static Color rgba(int rgb, float alpha) {
        return alpha(rgb(rgb), alpha);
    }

    public static Color transparent(Color c) { return alpha(c, 0f); }

    public static Color alpha(Color c, float alpha) {
        int a = Math.round(Math.max(0f, Math.min(1f, alpha)) * 255f);
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    /** Linear mix: t=0 gives {@code a}, t=1 gives {@code b}. Alpha is mixed too. */
    public static Color mix(Color a, Color b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        return new Color(
            lerp(a.getRed(), b.getRed(), t),
            lerp(a.getGreen(), b.getGreen(), t),
            lerp(a.getBlue(), b.getBlue(), t),
            lerp(a.getAlpha(), b.getAlpha(), t));
    }

    public static Color lighten(Color c, float amount) { return withAlphaOf(mix(c, Color.WHITE, amount), c); }

    public static Color darken(Color c, float amount) { return withAlphaOf(mix(c, Color.BLACK, amount), c); }

    /** Contrast ratio of two opaque colors, from 1 to 21 (WCAG). Normal text needs 4.5. */
    public static double contrast(Color a, Color b) {
        double la = luminance(a), lb = luminance(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    /** {@code c} for text over {@code background}: moved towards {@code text} only as much as it takes to be read. */
    public static Color readable(Color c, Color background, Color text) {
        for (int i = 0; i < 20; i++) {
            Color mixed = mix(c, text, i / 20f);
            if (contrast(mixed, background) >= 4.5) return mixed;
        }
        return text;
    }

    private static double luminance(Color c) {
        return 0.2126 * linear(c.getRed()) + 0.7152 * linear(c.getGreen()) + 0.0722 * linear(c.getBlue());
    }

    private static double linear(int channel) {
        double v = channel / 255.0;
        return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }

    private static int lerp(int a, int b, float t) { return Math.round(a + (b - a) * t); }

    /** Keeps this color's rgb but takes the alpha of {@code src}. */
    private static Color withAlphaOf(Color c, Color src) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), src.getAlpha());
    }
}
