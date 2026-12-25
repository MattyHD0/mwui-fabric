package dev.mwtty.mwui.icon;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A folder of SVG icons, one per glyph ({@code check.svg}, {@code chevron_down.svg}...). The theme picks it with
 * {@link dev.mwtty.mwui.theme.Tokens#ICONS}. Icons a set does not have come from {@link #MODERN}.
 *
 * @param folder classpath folder, for example {@code /assets/mymod/icons}
 */
public record IconSet(String folder) {
    /** Solid shapes with smooth edges. The default. */
    public static final IconSet MODERN = new IconSet("/assets/mwui/icons/modern");
    /** Pixel art on a 9x9 grid, drawn in whole pixels. Plus, minus and cross have the stroke and height of the letters of the font. */
    public static final IconSet MINECRAFT = new IconSet("/assets/mwui/icons/minecraft");

    private static final Map<String, SvgShape> SHAPES = new ConcurrentHashMap<>();

    public IconSet {
        Objects.requireNonNull(folder);
        if (!folder.startsWith("/") || folder.endsWith("/")) throw new IllegalArgumentException("Expected /path/to/folder, got " + folder);
    }

    /** The outline of {@code name} (without {@code .svg}), loaded once. */
    public SvgShape shape(String name) {
        return SHAPES.computeIfAbsent(folder + "/" + name + ".svg", path -> {
            SvgShape shape = SvgShape.load(path);
            if (shape == null) shape = SvgShape.load(MODERN.folder + "/" + name + ".svg");
            if (shape == null) throw new IllegalStateException("No icon " + path);
            return shape;
        });
    }
}
