package dev.mwtty.mwui.theme;

import dev.mwtty.mwui.font.FontFamily;
import dev.mwtty.mwui.icon.IconSet;

public final class Themes {
    private Themes() {}

    /** Default theme: all tokens at their built-in (dark) defaults. */
    public static final Theme DARK = Theme.empty();

    public static final Theme LIGHT = Theme.empty()
        .with(Tokens.BACKGROUND, Colors.rgb(0xF8FAFC))
        .with(Tokens.SURFACE, Colors.rgb(0xFFFFFF))
        .with(Tokens.SURFACE_VARIANT, Colors.rgb(0xF1F5F9))
        .with(Tokens.PRIMARY, Colors.rgb(0x2563EB))
        .with(Tokens.ON_PRIMARY, Colors.rgb(0xFFFFFF))
        .with(Tokens.ACCENT, Colors.rgb(0x7C3AED))
        .with(Tokens.DANGER, Colors.rgb(0xDC2626))
        .with(Tokens.WARNING, Colors.rgb(0xD97706))
        .with(Tokens.SUCCESS, Colors.rgb(0x16A34A))
        .with(Tokens.TEXT, Colors.rgb(0x0F172A))
        .with(Tokens.TEXT_MUTED, Colors.rgb(0x64748B))
        .with(Tokens.TEXT_DISABLED, Colors.rgb(0x94A3B8))
        .with(Tokens.BORDER, Colors.rgb(0xE2E8F0))
        .with(Tokens.BORDER_FOCUS, Colors.rgb(0x3B82F6))
        .with(Tokens.OVERLAY, Colors.rgba(0x000000, 0.4f))
        .with(Tokens.SHADOW, Colors.rgba(0x000000, 0.15f));

    /** Pastel claro: cielo, azul primario. */
    public static final Theme PASTEL_CLOUD = Theme.empty()
        .with(Tokens.BACKGROUND, Colors.rgb(0xF7FBFF))
        .with(Tokens.SURFACE, Colors.rgb(0xFFFFFF))
        .with(Tokens.SURFACE_VARIANT, Colors.rgb(0xEAF6FD))
        .with(Tokens.PRIMARY, Colors.rgb(0x8AD8F7))
        .with(Tokens.ON_PRIMARY, Colors.rgb(0x0B3A4D))
        .with(Tokens.ACCENT, Colors.rgb(0xF5A9B8))
        .with(Tokens.DANGER, Colors.rgb(0xE8758A))
        .with(Tokens.WARNING, Colors.rgb(0xF2C078))
        .with(Tokens.SUCCESS, Colors.rgb(0x7FD1AE))
        .with(Tokens.TEXT, Colors.rgb(0x2B3A4A))
        .with(Tokens.TEXT_MUTED, Colors.rgb(0x6B7C8F))
        .with(Tokens.TEXT_DISABLED, Colors.rgb(0xA7B4C2))
        .with(Tokens.BORDER, Colors.rgb(0xD6E6F2))
        .with(Tokens.BORDER_FOCUS, Colors.rgb(0x5BCEFA))
        .with(Tokens.OVERLAY, Colors.rgba(0x000000, 0.35f))
        .with(Tokens.SHADOW, Colors.rgba(0x000000, 0.12f));

    /** Pastel claro: rubor suave, rosa primario. */
    public static final Theme PASTEL_BLUSH = Theme.empty()
        .with(Tokens.BACKGROUND, Colors.rgb(0xFFF8FA))
        .with(Tokens.SURFACE, Colors.rgb(0xFFFFFF))
        .with(Tokens.SURFACE_VARIANT, Colors.rgb(0xFDEBF0))
        .with(Tokens.PRIMARY, Colors.rgb(0xF5A9B8))
        .with(Tokens.ON_PRIMARY, Colors.rgb(0x4A1D2A))
        .with(Tokens.ACCENT, Colors.rgb(0x8AD8F7))
        .with(Tokens.DANGER, Colors.rgb(0xE5606F))
        .with(Tokens.WARNING, Colors.rgb(0xF0B968))
        .with(Tokens.SUCCESS, Colors.rgb(0x7CCBA6))
        .with(Tokens.TEXT, Colors.rgb(0x3D2A33))
        .with(Tokens.TEXT_MUTED, Colors.rgb(0x8A6E7B))
        .with(Tokens.TEXT_DISABLED, Colors.rgb(0xC3AEB8))
        .with(Tokens.BORDER, Colors.rgb(0xF6D5DE))
        .with(Tokens.BORDER_FOCUS, Colors.rgb(0xF5A9B8))
        .with(Tokens.OVERLAY, Colors.rgba(0x000000, 0.35f))
        .with(Tokens.SHADOW, Colors.rgba(0x000000, 0.12f));

    /** {@link #PASTEL_BLUSH} con esquinas mucho más redondas (los botones y campos quedan como píldoras) y títulos y botones con letra gruesa. */
    public static final Theme PASTEL_BUBBLE = PASTEL_BLUSH
        .with(Tokens.RADIUS_SM, 6f)
        .with(Tokens.RADIUS_MD, 10f)
        .with(Tokens.RADIUS_LG, 16f)
        .with(Tokens.FONT_DISPLAY, FontFamily.BUBBLE);

    /** Pastel oscuro: humo neutro, azul primario, foco rosa. */
    public static final Theme PASTEL_SMOKE = Theme.empty()
        .with(Tokens.BACKGROUND, Colors.rgb(0x202125))
        .with(Tokens.SURFACE, Colors.rgb(0x2B2C32))
        .with(Tokens.SURFACE_VARIANT, Colors.rgb(0x3A3B43))
        .with(Tokens.PRIMARY, Colors.rgb(0x9ADDF7))
        .with(Tokens.ON_PRIMARY, Colors.rgb(0x12263A))
        .with(Tokens.ACCENT, Colors.rgb(0xF7BCC9))
        .with(Tokens.DANGER, Colors.rgb(0xF29AA8))
        .with(Tokens.WARNING, Colors.rgb(0xF5D08F))
        .with(Tokens.SUCCESS, Colors.rgb(0x9BE0C2))
        .with(Tokens.TEXT, Colors.rgb(0xF4F4F6))
        .with(Tokens.TEXT_MUTED, Colors.rgb(0xB3B4BD))
        .with(Tokens.TEXT_DISABLED, Colors.rgb(0x74757F))
        .with(Tokens.BORDER, Colors.rgb(0x41424B))
        .with(Tokens.BORDER_FOCUS, Colors.rgb(0xF7BCC9))
        .with(Tokens.OVERLAY, Colors.rgba(0x000000, 0.6f))
        .with(Tokens.SHADOW, Colors.rgba(0x000000, 0.4f));

    /** Pastel oscuro: tonos empolvados, azul primario, foco rosa. */
    public static final Theme PASTEL_DUSK = Theme.empty()
        .with(Tokens.BACKGROUND, Colors.rgb(0x1F2433))
        .with(Tokens.SURFACE, Colors.rgb(0x2A3045))
        .with(Tokens.SURFACE_VARIANT, Colors.rgb(0x3A4160))
        .with(Tokens.PRIMARY, Colors.rgb(0x9ADDF7))
        .with(Tokens.ON_PRIMARY, Colors.rgb(0x17283A))
        .with(Tokens.ACCENT, Colors.rgb(0xF7BCC9))
        .with(Tokens.DANGER, Colors.rgb(0xF29AA8))
        .with(Tokens.WARNING, Colors.rgb(0xF5D08F))
        .with(Tokens.SUCCESS, Colors.rgb(0x9BE0C2))
        .with(Tokens.TEXT, Colors.rgb(0xF5F7FF))
        .with(Tokens.TEXT_MUTED, Colors.rgb(0xB5BCD6))
        .with(Tokens.TEXT_DISABLED, Colors.rgb(0x7580A0))
        .with(Tokens.BORDER, Colors.rgb(0x3F4666))
        .with(Tokens.BORDER_FOCUS, Colors.rgb(0xF7BCC9))
        .with(Tokens.OVERLAY, Colors.rgba(0x000000, 0.6f))
        .with(Tokens.SHADOW, Colors.rgba(0x000000, 0.4f));

    /** Aproximación de Discord Onyx: casi negro, primario blurple. Los grises son estimados. */
    public static final Theme ONYX = Theme.empty()
        .with(Tokens.BACKGROUND, Colors.rgb(0x0B0B0D))
        .with(Tokens.SURFACE, Colors.rgb(0x0E0E11))
        .with(Tokens.SURFACE_VARIANT, Colors.rgb(0x1A1A1E))
        .with(Tokens.PRIMARY, Colors.rgb(0x5865F2))
        .with(Tokens.ON_PRIMARY, Colors.rgb(0xFFFFFF))
        .with(Tokens.ACCENT, Colors.rgb(0xC9CDFB))
        .with(Tokens.DANGER, Colors.rgb(0xDA373C))
        .with(Tokens.WARNING, Colors.rgb(0xF0B232))
        .with(Tokens.SUCCESS, Colors.rgb(0x23A55A))
        .with(Tokens.TEXT, Colors.rgb(0xF2F3F5))
        .with(Tokens.TEXT_MUTED, Colors.rgb(0x949BA4))
        .with(Tokens.TEXT_DISABLED, Colors.rgb(0x6D6F78))
        .with(Tokens.BORDER, Colors.rgb(0x232328))
        .with(Tokens.BORDER_FOCUS, Colors.rgb(0x5865F2))
        .with(Tokens.OVERLAY, Colors.rgba(0x000000, 0.7f))
        .with(Tokens.SHADOW, Colors.rgba(0x000000, 0.5f));

    /** Aspecto de Minecraft: su fuente, iconos pixelados, esquinas rectas, grises de piedra y botones verdes. */
    public static final Theme MINECRAFTLY = Theme.empty()
        .with(Tokens.FONT, FontFamily.MINECRAFT)
        .with(Tokens.ICONS, IconSet.MINECRAFT)
        .with(Tokens.RADIUS_SM, 0f)
        .with(Tokens.RADIUS_MD, 0f)
        .with(Tokens.RADIUS_LG, 0f)
        .with(Tokens.RADIUS_FULL, 0f)
        .with(Tokens.BACKGROUND, Colors.rgb(0x313233))
        .with(Tokens.SURFACE, Colors.rgb(0x3F4041))
        .with(Tokens.SURFACE_VARIANT, Colors.rgb(0x58585A))
        .with(Tokens.PRIMARY, Colors.rgb(0x3C8527))
        .with(Tokens.ON_PRIMARY, Colors.rgb(0xFFFFFF))
        .with(Tokens.SECONDARY, Colors.rgb(0x6D6D6F))
        .with(Tokens.ACCENT, Colors.rgb(0x6CC349))
        .with(Tokens.DANGER, Colors.rgb(0xD64545))
        .with(Tokens.WARNING, Colors.rgb(0xFFAA00))
        .with(Tokens.SUCCESS, Colors.rgb(0x6CC349))
        .with(Tokens.TEXT, Colors.rgb(0xFFFFFF))
        .with(Tokens.TEXT_MUTED, Colors.rgb(0xC6C6C6))
        .with(Tokens.TEXT_DISABLED, Colors.rgb(0x8C8D90))
        .with(Tokens.BORDER, Colors.rgb(0x1E1E1F))
        .with(Tokens.BORDER_FOCUS, Colors.rgb(0xFFFFFF))
        .with(Tokens.OVERLAY, Colors.rgba(0x000000, 0.6f))
        .with(Tokens.SHADOW, Colors.rgba(0x000000, 0.35f));

    public static final Theme DEFAULT = DARK;

    /** Every built-in theme by display name, in selector order. */
    public static final java.util.Map<String, Theme> ALL;

    static {
        java.util.Map<String, Theme> m = new java.util.LinkedHashMap<>();
        m.put("Dark", DARK);
        m.put("Light", LIGHT);
        m.put("Onyx", ONYX);
        m.put("Minecraftly", MINECRAFTLY);
        m.put("Pastel Cloud", PASTEL_CLOUD);
        m.put("Pastel Blush", PASTEL_BLUSH);
        m.put("Pastel Bubble", PASTEL_BUBBLE);
        m.put("Pastel Smoke", PASTEL_SMOKE);
        m.put("Pastel Dusk", PASTEL_DUSK);
        ALL = java.util.Collections.unmodifiableMap(m);
    }
}
