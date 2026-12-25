package dev.mwtty.mwui.font;

import gg.essential.elementa.font.DefaultFonts;
import gg.essential.elementa.font.FontProvider;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/**
 * The font of a theme ({@link dev.mwtty.mwui.theme.Tokens#FONT}): a list of font files in order of preference. The first
 * one that exists is used, and the ones after it supply the characters it lacks. The font of Minecraft is always the
 * last resort, for single characters and for when no file exists.
 *
 * @param sources each one is the name of a file in the font folders of the system ({@code "segoeui.ttf"}, upper and
 *                lower case are the same) or, if it starts with a slash, a classpath resource ({@code "/assets/mymod/fonts/title.ttf"})
 */
public record FontFamily(List<String> sources) {
    /** The font of Minecraft, with the changes of the resource packs. */
    public static final FontFamily MINECRAFT = new FontFamily(List.of());

    /** Clean sans serif, close to the one of Discord. Segoe UI on Windows, and its nearest relatives elsewhere. The default. */
    public static final FontFamily SANS = of(
        "segoeui.ttf", "tahoma.ttf", "arial.ttf",                                       // Windows
        "HelveticaNeue.ttc", "Helvetica.ttc",                                           // macOS
        "NotoSans-Regular.ttf", "OpenSans-Regular.ttf", "DejaVuSans.ttf", "LiberationSans-Regular.ttf"); // Linux

    /** Cherry Bomb One, included in MWUI: very thick and round, for titles and buttons. {@link #SANS} supplies what it lacks. */
    public static final FontFamily BUBBLE = new FontFamily(Stream.concat(
        Stream.of("/assets/mwui/fonts/cherry_bomb_one.ttf"), SANS.sources.stream()).toList());

    private static final Map<FontFamily, FontProvider> PROVIDERS = new ConcurrentHashMap<>();

    public FontFamily {
        sources = List.copyOf(sources);
    }

    public static FontFamily of(String... sources) { return new FontFamily(List.of(sources)); }

    /** What Elementa components draw with: {@code uiText.setFontProvider(theme.get(Tokens.FONT).provider())}. */
    public FontProvider provider() {
        return PROVIDERS.computeIfAbsent(this, family -> {
            FontProvider font = family.sources.isEmpty() ? null : SmoothFont.load(family.sources);
            return font != null ? font : DefaultFonts.getVANILLA_FONT_RENDERER();
        });
    }

    /** Width of {@code text} in GUI pixels at a font scale of 1. */
    public float width(String text) { return provider().getStringWidth(text, 10f); }
}
