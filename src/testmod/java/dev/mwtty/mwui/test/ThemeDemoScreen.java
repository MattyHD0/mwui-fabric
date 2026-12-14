package dev.mwtty.mwui.test;

import dev.mwtty.mwui.core.RoundedBox;
import dev.mwtty.mwui.core.ThemeOverride;
import dev.mwtty.mwui.core.ThemeRoot;
import dev.mwtty.mwui.theme.Colors;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Themes;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.ElementaVersion;
import dev.mwtty.mwui.screen.MWScreen;
import gg.essential.elementa.constraints.CenterConstraint;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;

/**
 * Theme demo: two roots (dark / light) side by side. Click the top card of a pane to hot-swap that
 * pane's theme. The bottom card of each pane sits inside a ThemeOverride that tints it red.
 */
public class ThemeDemoScreen extends MWScreen {
    public ThemeDemoScreen() {
        super(Themes.DARK, null);
        getWindow().addChild(pane(Themes.DARK, 0f));
        getWindow().addChild(pane(Themes.LIGHT, 0.5f));
    }

    private static ThemeRoot pane(Theme initial, float xRel) {
        ThemeRoot root = new ThemeRoot(initial);
        root.getConstraints().setX(new RelativeConstraint(xRel));
        root.getConstraints().setY(new PixelConstraint(0f));
        root.getConstraints().setWidth(new RelativeConstraint(0.5f));
        root.getConstraints().setHeight(new RelativeConstraint(1f));

        RoundedBox background = new RoundedBox().fillToken(Tokens.BACKGROUND).radiusToken(Tokens.RADIUS_LG);
        place(background, new CenterConstraint(), new CenterConstraint(), 0.9f, 0.9f);
        root.addChild(background);

        RoundedBox card = new RoundedBox().shadow(true);
        place(card, new CenterConstraint(), new PixelConstraint(16f), 0.7f, 0.3f);
        card.onMouseClickConsumer(e -> root.setTheme(root.getTheme().equals(Themes.DARK) ? Themes.LIGHT : Themes.DARK));
        background.content().addChild(card);

        ThemeOverride danger = new ThemeOverride(t -> t
            .with(Tokens.SURFACE, Colors.mix(t.get(Tokens.SURFACE), Colors.rgb(0xEF4444), 0.25f))
            .with(Tokens.BORDER, Colors.rgb(0xEF4444)));
        place(danger, new CenterConstraint(), new PixelConstraint(16f, true, false), 0.7f, 0.3f);
        RoundedBox tinted = new RoundedBox().radiusToken(Tokens.RADIUS_FULL).shadow(true);
        place(tinted, new PixelConstraint(0f), new PixelConstraint(0f), 1f, 1f);
        danger.addChild(tinted);
        background.content().addChild(danger);
        return root;
    }

    private static void place(gg.essential.elementa.UIComponent c, gg.essential.elementa.constraints.XConstraint x,
                              gg.essential.elementa.constraints.YConstraint y, float w, float h) {
        c.getConstraints().setX(x);
        c.getConstraints().setY(y);
        c.getConstraints().setWidth(new RelativeConstraint(w));
        c.getConstraints().setHeight(new RelativeConstraint(h));
    }
}
