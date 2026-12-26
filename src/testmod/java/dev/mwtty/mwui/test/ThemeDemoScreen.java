package dev.mwtty.mwui.test;

import dev.mwtty.mwui.component.button.Button;
import dev.mwtty.mwui.component.display.Badge;
import dev.mwtty.mwui.component.display.Chip;
import dev.mwtty.mwui.component.display.Icon;
import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.component.feedback.ProgressBar;
import dev.mwtty.mwui.component.input.TextInput;
import dev.mwtty.mwui.component.layout.Flow;
import dev.mwtty.mwui.component.layout.Stack;
import dev.mwtty.mwui.component.select.Dropdown;
import dev.mwtty.mwui.component.slider.Slider;
import dev.mwtty.mwui.component.toggle.Checkbox;
import dev.mwtty.mwui.component.toggle.SegmentedControl;
import dev.mwtty.mwui.component.toggle.Toggle;
import dev.mwtty.mwui.core.RoundedBox;
import dev.mwtty.mwui.core.Sizes;
import dev.mwtty.mwui.core.ThemeOverride;
import dev.mwtty.mwui.core.ThemeRoot;
import dev.mwtty.mwui.screen.MWScreen;
import dev.mwtty.mwui.theme.Colors;
import dev.mwtty.mwui.theme.Themes;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.components.UIContainer;
import gg.essential.elementa.constraints.AdditiveConstraint;
import gg.essential.elementa.constraints.CenterConstraint;
import gg.essential.elementa.constraints.ChildBasedMaxSizeConstraint;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;

import java.util.List;

/**
 * The same settings card in three theme roots side by side: square, default and very round corners. The dropdown of
 * each one swaps its theme. The button at the bottom is in a ThemeOverride that tints it red.
 */
public class ThemeDemoScreen extends MWScreen {
    private static final List<String> SHOWN = List.of("Minecraftly", "Dark", "Pastel Bubble");

    public ThemeDemoScreen() {
        super(Themes.DARK, null);
        for (int i = 0; i < SHOWN.size(); i++) root().addChild(pane(SHOWN.get(i), i));
    }

    private static ThemeRoot pane(String name, int index) {
        ThemeRoot root = new ThemeRoot(Themes.ALL.get(name));
        root.getConstraints().setX(new RelativeConstraint((float) index / SHOWN.size()));
        root.getConstraints().setY(new PixelConstraint(0f));
        // one pixel more, under the next pane, so that rounding leaves no gap
        root.getConstraints().setWidth(new AdditiveConstraint(new RelativeConstraint(1f / SHOWN.size()), new PixelConstraint(1f)));
        root.getConstraints().setHeight(new AdditiveConstraint(new RelativeConstraint(1f), new PixelConstraint(1f)));

        // a tint of the primary color, so that the panes stand apart
        RoundedBox background = new RoundedBox().fill(t -> Colors.mix(t.get(Tokens.BACKGROUND), t.get(Tokens.PRIMARY), 0.22f))
            .border(t -> Colors.mix(t.get(Tokens.BACKGROUND), t.get(Tokens.PRIMARY), 0.22f));
        background.style(t -> t.with(Tokens.RADIUS_MD, 0f));
        background.getConstraints().setWidth(new RelativeConstraint(1f));
        background.getConstraints().setHeight(new RelativeConstraint(1f));
        root.addChild(background);

        Label title = new Label(name).scale(2f).display(), radius = Label.muted(radiusOf(name));
        Dropdown<String> picker = wide(new Dropdown<>(List.copyOf(Themes.ALL.keySet()), name));
        picker.value().onChange(next -> {
            root.setTheme(Themes.ALL.get(next));
            title.setText(next);
            radius.setText(radiusOf(next));
        });

        TextInput player = wide(new TextInput("Player name").icon(Icon.Glyph.SEARCH));
        player.setText("Steve");
        ThemeOverride danger = new ThemeOverride(t -> t.with(Tokens.PRIMARY, t.get(Tokens.DANGER)));
        danger.getConstraints().setWidth(new RelativeConstraint(1f));
        danger.getConstraints().setHeight(new ChildBasedMaxSizeConstraint());
        danger.addChild(new Button("Reset everything").width(new RelativeConstraint(1f)));

        Stack page = Stack.vertical().gap(10f).add(
            Stack.vertical().gap(3f).add(title, radius),
            GalleryScreen.section("Theme", picker),
            GalleryScreen.section("Video",
                new SegmentedControl<>(List.of("Low", "Medium", "High"), "High"),
                wide(new Slider(0, 100, 70, 5).showValue()),
                apart(new Label("Smooth lighting"), new Toggle(true)),
                apart(new Label("Show clouds"), new Toggle(false)),
                new Checkbox("Fullscreen", true)),
            GalleryScreen.section("Profile", player,
                new Flow().add(new Badge("Online", Badge.Tone.SUCCESS), new Badge("Beta", Badge.Tone.WARNING),
                    new Chip("Survival").onRemove(() -> { })),
                wide(new ProgressBar(0.6f)),
                new Flow().add(new Button("Save"), new Button("Options", Button.Variant.SECONDARY).icon(Icon.Glyph.GEAR),
                    new Button("Cancel", Button.Variant.OUTLINE))),
            danger);
        page.getConstraints().setX(new CenterConstraint());
        page.getConstraints().setY(new CenterConstraint());
        page.getConstraints().setWidth(Sizes.relativeMinus(36f));
        root.addChild(page);
        return root;
    }

    private static String radiusOf(String name) {
        var theme = Themes.ALL.get(name);
        return "Corner radius " + Math.round(theme.get(Tokens.RADIUS_MD)) + (theme.equals(Themes.DEFAULT) ? " (default theme)" : "");
    }

    private static <C extends UIComponent> C wide(C c) {
        c.getConstraints().setWidth(new RelativeConstraint(1f));
        return c;
    }

    /** One component at each end of the line. */
    private static UIComponent apart(UIComponent left, UIComponent right) {
        UIContainer line = wide(new UIContainer());
        line.getConstraints().setHeight(new ChildBasedMaxSizeConstraint());
        left.getConstraints().setY(new CenterConstraint());
        right.getConstraints().setX(new PixelConstraint(0f, true, false));
        line.addChild(left);
        line.addChild(right);
        return line;
    }
}
