package dev.mwtty.mwui.theme;

import dev.mwtty.mwui.font.FontFamily;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ThemeTest {
    @Test
    void unsetTokensFallBackToDefaults() {
        assertEquals(Tokens.PRIMARY.defaultValue(), Theme.empty().get(Tokens.PRIMARY));
    }

    @Test
    void withDoesNotMutateOriginal() {
        Theme base = Theme.empty();
        Theme red = base.with(Tokens.PRIMARY, Color.RED);
        assertEquals(Color.RED, red.get(Tokens.PRIMARY));
        assertEquals(Tokens.PRIMARY.defaultValue(), base.get(Tokens.PRIMARY));
        assertFalse(base.has(Tokens.PRIMARY));
    }

    @Test
    void mergeLetsOverrideWinAndKeepsRest() {
        Theme parent = Themes.LIGHT;
        Theme override = Theme.empty().with(Tokens.PRIMARY, Color.GREEN);
        Theme merged = parent.merge(override);
        assertEquals(Color.GREEN, merged.get(Tokens.PRIMARY));
        assertEquals(Themes.LIGHT.get(Tokens.SURFACE), merged.get(Tokens.SURFACE));
    }

    @Test
    void equalityIsByValue() {
        assertEquals(Theme.empty().with(Tokens.PRIMARY, Color.RED), Theme.empty().with(Tokens.PRIMARY, Color.RED));
        assertNotEquals(Themes.DARK, Themes.LIGHT);
    }

    @Test
    void customTokensWork() {
        Token<Integer> columns = Token.of("mymod.columns", 3);
        assertEquals(3, Theme.empty().get(columns));
        assertEquals(5, Theme.empty().with(columns, 5).get(columns));
    }

    @Test
    void colorMixAndAlpha() {
        assertEquals(new Color(128, 128, 128, 255), Colors.mix(Color.BLACK, Color.WHITE, 0.5f));
        assertEquals(128, Colors.alpha(Color.RED, 0.5f).getAlpha());
        assertEquals(255, Colors.lighten(Color.RED, 1f).getGreen());
    }

    @Test
    void onlyMinecraftlyUsesTheMinecraftFontAndSquareCorners() {
        Themes.ALL.forEach((name, theme) -> {
            boolean minecraft = theme == Themes.MINECRAFTLY;
            assertEquals(minecraft ? FontFamily.MINECRAFT : FontFamily.SANS, theme.get(Tokens.FONT), name);
            for (Token<Float> radius : List.of(Tokens.RADIUS_SM, Tokens.RADIUS_MD, Tokens.RADIUS_LG, Tokens.RADIUS_FULL)) {
                assertEquals(minecraft, theme.get(radius) == 0f, name + " " + radius);
            }
        });
    }

    @Test
    void contrastFollowsWcag() {
        assertEquals(21.0, Colors.contrast(Color.BLACK, Color.WHITE), 0.01);
        assertEquals(1.0, Colors.contrast(Color.RED, Color.RED), 0.01);
        assertEquals(Color.BLACK, Colors.readable(Color.BLACK, Color.WHITE, Color.RED), "already readable: unchanged");
    }

    @Test
    void statusTextCanBeReadInEveryTheme() {
        List<Theme> themes = List.of(Themes.DARK, Themes.LIGHT, Themes.PASTEL_CLOUD, Themes.PASTEL_BLUSH, Themes.PASTEL_BUBBLE,
            Themes.PASTEL_SMOKE, Themes.PASTEL_DUSK, Themes.ONYX, Themes.MINECRAFTLY);
        for (Theme t : themes) {
            for (Token<Color> tone : List.of(Tokens.TEXT_MUTED, Tokens.PRIMARY, Tokens.SUCCESS, Tokens.WARNING, Tokens.DANGER)) {
                Color badge = Colors.mix(t.get(Tokens.SURFACE), t.get(tone), 0.18f);
                for (Color background : List.of(badge, t.get(Tokens.SURFACE), t.get(Tokens.BACKGROUND))) {
                    Color text = Colors.readable(t.get(tone), background, t.get(Tokens.TEXT));
                    assertTrue(Colors.contrast(text, background) >= 4.5, "theme " + themes.indexOf(t) + ", " + tone + " on " + background);
                }
            }
        }
    }
}
