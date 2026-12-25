package dev.mwtty.mwui.theme;

import dev.mwtty.mwui.font.FontFamily;
import dev.mwtty.mwui.icon.IconSet;
import gg.essential.elementa.constraints.animation.AnimationStrategy;
import gg.essential.elementa.constraints.animation.Animations;

import java.awt.Color;

/** Built-in design tokens. Defaults are the dark theme values; see {@link Themes}. */
public final class Tokens {
    private Tokens() {}

    // ---- colors ----
    public static final Token<Color> BACKGROUND = Token.of("color.background", Colors.rgb(0x0F1115));
    public static final Token<Color> SURFACE = Token.of("color.surface", Colors.rgb(0x1A1D23));
    public static final Token<Color> SURFACE_VARIANT = Token.of("color.surfaceVariant", Colors.rgb(0x242830));
    public static final Token<Color> PRIMARY = Token.of("color.primary", Colors.rgb(0x3B82F6));
    public static final Token<Color> ON_PRIMARY = Token.of("color.onPrimary", Colors.rgb(0xFFFFFF));
    public static final Token<Color> SECONDARY = Token.of("color.secondary", Colors.rgb(0x64748B));
    public static final Token<Color> ACCENT = Token.of("color.accent", Colors.rgb(0x8B5CF6));
    public static final Token<Color> DANGER = Token.of("color.danger", Colors.rgb(0xEF4444));
    public static final Token<Color> WARNING = Token.of("color.warning", Colors.rgb(0xF59E0B));
    public static final Token<Color> SUCCESS = Token.of("color.success", Colors.rgb(0x22C55E));
    public static final Token<Color> TEXT = Token.of("color.text", Colors.rgb(0xE5E7EB));
    public static final Token<Color> TEXT_MUTED = Token.of("color.textMuted", Colors.rgb(0x9CA3AF));
    public static final Token<Color> TEXT_DISABLED = Token.of("color.textDisabled", Colors.rgb(0x6B7280));
    public static final Token<Color> BORDER = Token.of("color.border", Colors.rgb(0x2F343D));
    public static final Token<Color> BORDER_FOCUS = Token.of("color.borderFocus", Colors.rgb(0x60A5FA));
    public static final Token<Color> OVERLAY = Token.of("color.overlay", Colors.rgba(0x000000, 0.6f));
    public static final Token<Color> SHADOW = Token.of("color.shadow", Colors.rgba(0x000000, 0.35f));

    // ---- shape (gui pixels) ----
    /** Rounded corners. 0 in the four radius tokens makes everything square, pills and circles included. */
    public static final Token<Float> RADIUS_SM = Token.of("shape.radiusSm", 3f);
    public static final Token<Float> RADIUS_MD = Token.of("shape.radiusMd", 5f);
    public static final Token<Float> RADIUS_LG = Token.of("shape.radiusLg", 8f);
    /** Pill / circle: clamped to half of the component's smaller side when drawn. */
    public static final Token<Float> RADIUS_FULL = Token.of("shape.radiusFull", 9999f);
    public static final Token<Float> BORDER_WIDTH = Token.of("shape.borderWidth", 1f);
    public static final Token<Float> FOCUS_RING_WIDTH = Token.of("shape.focusRingWidth", 2f);

    // ---- spacing ----
    public static final Token<Float> SPACING_XS = Token.of("space.xs", 2f);
    public static final Token<Float> SPACING_SM = Token.of("space.sm", 4f);
    public static final Token<Float> SPACING_MD = Token.of("space.md", 8f);
    public static final Token<Float> SPACING_LG = Token.of("space.lg", 12f);
    public static final Token<Float> SPACING_XL = Token.of("space.xl", 16f);

    // ---- sizing ----
    public static final Token<Float> CONTROL_HEIGHT_SM = Token.of("size.controlSm", 16f);
    public static final Token<Float> CONTROL_HEIGHT_MD = Token.of("size.controlMd", 20f);
    public static final Token<Float> CONTROL_HEIGHT_LG = Token.of("size.controlLg", 26f);

    // ---- text ----
    public static final Token<FontFamily> FONT = Token.of("font.family", FontFamily.SANS);
    /** Font of titles and buttons, for one that is hard to read in small text. A theme without it uses {@link #FONT} there too. */
    public static final Token<FontFamily> FONT_DISPLAY = Token.of("font.display", FontFamily.SANS);
    public static final Token<Float> FONT_SCALE = Token.of("font.scale", 1f);

    // ---- icons ----
    public static final Token<IconSet> ICONS = Token.of("icons.set", IconSet.MODERN);

    // ---- motion ----
    /** Seconds. 0 disables animations. */
    public static final Token<Float> ANIM_DURATION = Token.of("motion.duration", 0.15f);
    public static final Token<AnimationStrategy> ANIM_STRATEGY = Token.of("motion.strategy", Animations.OUT_EXP);
}
