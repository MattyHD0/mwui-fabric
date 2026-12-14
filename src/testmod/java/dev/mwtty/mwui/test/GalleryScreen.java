package dev.mwtty.mwui.test;

import dev.mwtty.mwui.component.button.Button;
import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.component.feedback.Dialog;
import dev.mwtty.mwui.component.feedback.Toast;
import dev.mwtty.mwui.component.feedback.Toasts;
import dev.mwtty.mwui.component.select.Dropdown;
import dev.mwtty.mwui.component.input.NumberInput;
import dev.mwtty.mwui.component.input.TextInput;
import dev.mwtty.mwui.component.layout.Divider;
import dev.mwtty.mwui.component.layout.Panel;
import dev.mwtty.mwui.component.layout.ScrollPanel;
import dev.mwtty.mwui.component.layout.Stack;
import dev.mwtty.mwui.component.slider.Slider;
import dev.mwtty.mwui.component.toggle.Checkbox;
import dev.mwtty.mwui.component.toggle.Toggle;
import dev.mwtty.mwui.core.ThemeRoot;
import dev.mwtty.mwui.theme.Themes;
import gg.essential.elementa.ElementaVersion;
import gg.essential.elementa.UIComponent;
import dev.mwtty.mwui.screen.MWScreen;
import gg.essential.elementa.constraints.AdditiveConstraint;
import gg.essential.elementa.constraints.CenterConstraint;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;

/** Phase 3 gallery: every basic component, live values, and a theme switch. */
public class GalleryScreen extends MWScreen {
    private final ThemeRoot root = root();

    public GalleryScreen() {
        super(Themes.DARK, null);

        Panel card = new Panel();
        card.shadow(true);
        card.getConstraints().setX(new CenterConstraint());
        card.getConstraints().setY(new CenterConstraint());
        card.getConstraints().setWidth(new PixelConstraint(420f));
        card.getConstraints().setHeight(new RelativeConstraint(0.92f));
        root.addChild(card);

        ScrollPanel scroll = new ScrollPanel();
        scroll.getConstraints().setWidth(new RelativeConstraint(1f));
        scroll.getConstraints().setHeight(new RelativeConstraint(1f));
        card.add(scroll);

        Stack page = Stack.vertical().gap(14f);
        page.getConstraints().setWidth(dev.mwtty.mwui.core.Sizes.relativeMinus(12f));
        scroll.add(page);

        Label status = Label.muted("Values appear here");

        Dropdown<String> biome = new Dropdown<>(java.util.List.of("Plains", "Desert", "Forest", "Taiga", "Jungle", "Swamp",
            "Savanna", "Badlands", "Ocean", "Mountains", "Mushroom Fields", "Ice Spikes"), "Forest")
            .searchable(true).placeholder("Biome");
        biome.getConstraints().setWidth(new PixelConstraint(200f));
        biome.value().onChange(v -> status.setText("Biome = " + v));
        Dropdown<Button.Size> sizes = Dropdown.ofEnum(Button.Size.class, Button.Size.MD);
        sizes.value().onChange(v -> status.setText("Size = " + v));

        Button hinted = new Button("Hover me", Button.Variant.OUTLINE).tooltip("Tooltips follow the theme too");
        Button confirm = new Button("Confirm dialog", Button.Variant.SECONDARY);
        confirm.onClick(() -> Dialog.confirm(confirm, "Delete profile?", "This removes the profile and its settings. You cannot undo it.",
            "Delete", true, () -> Toasts.show(confirm, "Profile deleted", Toast.Type.DANGER)));
        Button info = new Button("Info toast", Button.Variant.OUTLINE).onClick(() -> Toasts.show(root, "Saved your settings", Toast.Type.INFO));
        Button ok = new Button("Success toast", Button.Variant.OUTLINE).onClick(() -> Toasts.show(root, "Config exported to disk", Toast.Type.SUCCESS));

        Dropdown<String> themePicker = new Dropdown<>(java.util.List.copyOf(Themes.ALL.keySet()), "Dark").placeholder("Theme");
        themePicker.getConstraints().setWidth(new PixelConstraint(200f));
        themePicker.value().onChange(name -> root.setTheme(Themes.ALL.get(name)));

        Slider volume = new Slider(0, 1, 0.5, 0.05).showValue();
        volume.getConstraints().setWidth(new PixelConstraint(240f));
        Slider count = Slider.ofInt(0, 10, 3).showValue();
        count.getConstraints().setWidth(new PixelConstraint(240f));
        volume.value().onChange(v -> status.setText("Volume = " + v));
        count.value().onChange(v -> status.setText("Count = " + v.intValue()));

        TextInput name = new TextInput("Player name").maxLength(16)
            .validator(s -> s.isBlank() ? "Required" : null);
        name.setText("Steve");
        name.getConstraints().setWidth(new PixelConstraint(240f));
        name.value().onChange(s -> status.setText("Name = \"" + s + "\""));

        NumberInput size = new NumberInput(0, 100, 25, 0.5);
        size.getConstraints().setWidth(new PixelConstraint(160f));
        size.value().onChange(v -> status.setText("Size = " + v));

        Toggle sounds = new Toggle(true);
        sounds.value().onChange(on -> status.setText("Sounds " + (on ? "on" : "off")));

        Checkbox partial = new Checkbox("Indeterminate", false).setIndeterminate(true);

        Button disabled = new Button("Disabled");
        disabled.setDisabled(true);
        Toggle disabledToggle = new Toggle(true);
        disabledToggle.setDisabled(true);

        dev.mwtty.mwui.component.toggle.SegmentedControl<String> seg = new dev.mwtty.mwui.component.toggle.SegmentedControl<>(
            java.util.List.of("Low", "Medium", "High", "Ultra"), "Medium");
        seg.value().onChange(v -> status.setText("Quality = " + v));
        dev.mwtty.mwui.component.toggle.RadioGroup<String> radio = new dev.mwtty.mwui.component.toggle.RadioGroup<>(
            java.util.List.of("Survival", "Creative", "Adventure"), "Survival");
        radio.value().onChange(v -> status.setText("Mode = " + v));
        dev.mwtty.mwui.component.feedback.ProgressBar progress = new dev.mwtty.mwui.component.feedback.ProgressBar(0.4f);
        progress.getConstraints().setWidth(new PixelConstraint(240f));
        dev.mwtty.mwui.component.layout.Tabs tabs = new dev.mwtty.mwui.component.layout.Tabs()
            .addTab("General", new Label("General settings go here"))
            .addTab("Video", new Label("Video settings go here"))
            .addTab("Audio", new Label("Audio settings go here"));
        dev.mwtty.mwui.component.layout.Collapsible collapsible = new dev.mwtty.mwui.component.layout.Collapsible("Advanced", false)
            .content(new Label("Hidden option one"), new Toggle(false));

        dev.mwtty.mwui.component.color.ColorSwatch swatch = new dev.mwtty.mwui.component.color.ColorSwatch(new java.awt.Color(0x3B82F6));
        swatch.value().onChange(c -> status.setText("Color = #" + Integer.toHexString(c.getRGB()).toUpperCase()));
        dev.mwtty.mwui.component.color.ColorPicker inlinePicker = new dev.mwtty.mwui.component.color.ColorPicker(new java.awt.Color(0xEF4444));
        inlinePicker.value().onChange(c -> status.setText("Picker = #" + Integer.toHexString(c.getRGB()).toUpperCase()));

        dev.mwtty.mwui.component.input.KeybindInput keybind = new dev.mwtty.mwui.component.input.KeybindInput(
            dev.mwtty.mwui.state.Keybind.key(gg.essential.universal.UKeyboard.KEY_K, false, false, false));
        keybind.value().onChange(k -> status.setText("Keybind = " + k.displayName()));
        dev.mwtty.mwui.component.slider.RangeSlider range = new dev.mwtty.mwui.component.slider.RangeSlider(0, 100, 20, 70, 1);
        range.getConstraints().setWidth(new PixelConstraint(240f));
        range.value().onChange(r -> status.setText("Range = " + r.low() + " .. " + r.high()));
        dev.mwtty.mwui.component.display.Chip chipA = new dev.mwtty.mwui.component.display.Chip("Plains");
        chipA.onRemove(() -> { status.setText("Removed Plains"); chipA.remove(); });
        dev.mwtty.mwui.component.display.Chip chipB = new dev.mwtty.mwui.component.display.Chip("No remove");

        dev.mwtty.mwui.component.select.MultiSelect<String> multi = new dev.mwtty.mwui.component.select.MultiSelect<>(
            java.util.List.of("Plains", "Desert", "Forest", "Taiga", "Jungle", "Swamp", "Savanna"), java.util.List.of("Plains", "Forest"));
        multi.value().onChange(v -> status.setText("Selected = " + v));
        dev.mwtty.mwui.component.select.ListEditor listEditor = new dev.mwtty.mwui.component.select.ListEditor(java.util.List.of("alpha", "beta"));
        listEditor.value().onChange(v -> status.setText("List = " + v));
        dev.mwtty.mwui.component.input.SearchBar search = new dev.mwtty.mwui.component.input.SearchBar();
        search.getConstraints().setWidth(new PixelConstraint(240f));
        search.value().onChange(v -> status.setText("Search = \"" + v + "\""));
        dev.mwtty.mwui.component.layout.Sidebar sidebar = new dev.mwtty.mwui.component.layout.Sidebar(java.util.List.of("General", "Video", "Audio", "Controls"), 0);
        sidebar.getConstraints().setWidth(new PixelConstraint(140f));
        sidebar.selected().onChange(i -> status.setText("Category #" + i));

        dev.mwtty.mwui.config.ConfigSpec demoSpec = DemoSettings.spec();
        Stack generated = Stack.vertical().gap(8f);
        for (dev.mwtty.mwui.config.ConfigCategory cat : demoSpec.categories()) {
            generated.add(Label.muted(cat.name()));
            for (dev.mwtty.mwui.config.Option<?> o : cat.options()) {
                generated.add(row(new Label(o.name()), dev.mwtty.mwui.config.ControlRegistry.create(o)));
            }
        }
        Button resetAll = new Button("Reset all", Button.Variant.OUTLINE).onClick(demoSpec::resetAll);
        generated.add(resetAll);

        page.add(
            Label.heading("MWUI gallery"),
            section("Theme", themePicker),
            new Divider(),
            section("Buttons",
                row(new Button("Primary").onClick(() -> status.setText("Primary clicked")),
                    new Button("Secondary", Button.Variant.SECONDARY),
                    new Button("Outline", Button.Variant.OUTLINE),
                    new Button("Ghost", Button.Variant.GHOST)),
                row(new Button("Danger", Button.Variant.DANGER).onClick(() -> status.setText("Danger clicked")),
                    new Button("Small").size(Button.Size.SM),
                    new Button("Large").size(Button.Size.LG),
                    disabled)),
            section("Checkbox & toggle",
                row(new Checkbox("Checked", true), partial, disabledBox()),
                row(sounds, new Label("Sounds"), disabledToggle)),
            section("Slider", volume, count),
            section("Text input", name),
            section("Number input", size),
            section("Dropdown", row(biome, sizes)),
            section("Overlays", row(hinted, confirm), row(info, ok)),
            section("Checklist: popover + theme switch (open the popover, press Next theme inside it)", themePopoverButton()),
            section("Checklist: searchable dropdown with 40 options (inside the scroll)", manyOptions()),
            new Divider(),
            Label.heading("Phase 5"),
            section("Segmented control", seg),
            section("Radio group", radio),
            section("Badges", row(new dev.mwtty.mwui.component.display.Badge("Neutral"),
                new dev.mwtty.mwui.component.display.Badge("Primary", dev.mwtty.mwui.component.display.Badge.Tone.PRIMARY),
                new dev.mwtty.mwui.component.display.Badge("OK", dev.mwtty.mwui.component.display.Badge.Tone.SUCCESS),
                new dev.mwtty.mwui.component.display.Badge("Warn", dev.mwtty.mwui.component.display.Badge.Tone.WARNING),
                new dev.mwtty.mwui.component.display.Badge("Error", dev.mwtty.mwui.component.display.Badge.Tone.DANGER))),
            section("Progress", progress, row(new Button("-10%", Button.Variant.OUTLINE).onClick(() -> progress.setValue(progress.value().get() - 0.1f)),
                new Button("+10%", Button.Variant.OUTLINE).onClick(() -> progress.setValue(progress.value().get() + 0.1f)))),
            section("Tabs", tabs),
            section("Collapsible", collapsible),
            section("Color swatch (popover)", swatch),
            section("Color picker (inline)", inlinePicker),
            section("Keybind", keybind),
            section("Range slider", range),
            section("Chips", row(chipA, chipB)),
            section("Multi select", multi),
            section("List editor", listEditor),
            section("Search bar", search),
            section("Sidebar", sidebar),
            section("Button group & spinner", row(new dev.mwtty.mwui.component.button.ButtonGroup(
                new Button("One", Button.Variant.OUTLINE), new Button("Two", Button.Variant.OUTLINE), new Button("Three", Button.Variant.OUTLINE)),
                new dev.mwtty.mwui.component.feedback.Spinner())),
            new Divider(),
            Label.heading("Phase 6"),
            section("Text area & password",
                new dev.mwtty.mwui.component.input.TextArea(3).setText("Several lines.\nEnter adds a line."),
                dev.mwtty.mwui.component.input.TextInput.password("Password"),
                new dev.mwtty.mwui.component.input.TextInput("Search or URL").icon(dev.mwtty.mwui.component.display.Icon.Glyph.SEARCH).prefix("https://"),
                new dev.mwtty.mwui.component.input.TextInput("Width").suffix("px")),
            section("Enum cycler (click or arrows)",
                new dev.mwtty.mwui.component.select.EnumCycler<>(java.util.List.of("Low", "Medium", "High", "Ultra"), "Medium")),
            section("Grid (3 columns)", new dev.mwtty.mwui.component.layout.Grid(3).gap(6f).add(
                new Button("One", Button.Variant.SECONDARY), new Button("Two", Button.Variant.SECONDARY),
                new Button("Three", Button.Variant.SECONDARY), new Button("Four", Button.Variant.OUTLINE),
                new Button("Five", Button.Variant.OUTLINE))),
            section("Icons", row(iconsRow())),
            section("Generated from annotations (saved to run/config/mwui-test.json)", generated),
            status);
    }

    private static Checkbox disabledBox() {
        Checkbox c = new Checkbox("Disabled", true);
        c.setDisabled(true);
        return c;
    }

    /** Opens a popover whose button switches the theme while the popover stays open. */
    private UIComponent themePopoverButton() {
        Button open = new Button("Open popover", Button.Variant.OUTLINE);
        dev.mwtty.mwui.component.feedback.Popover pop = new dev.mwtty.mwui.component.feedback.Popover().size(200f, 90f);
        java.util.List<String> names = java.util.List.copyOf(Themes.ALL.keySet());
        int[] index = {0};
        pop.add(Stack.vertical().gap(8f).add(
            new dev.mwtty.mwui.component.display.Label("Popover content"),
            new Button("Next theme").onClick(() -> {
                index[0] = (index[0] + 1) % names.size();
                root.setTheme(Themes.ALL.get(names.get(index[0])));
            })));
        open.onClick(() -> pop.show(open));
        return open;
    }

    private static UIComponent manyOptions() {
        java.util.List<String> items = new java.util.ArrayList<>();
        for (int i = 1; i <= 40; i++) items.add("Option " + i);
        Dropdown<String> d = new Dropdown<>(items, "Option 1").searchable(true).placeholder("Search...");
        d.getConstraints().setWidth(new PixelConstraint(200f));
        return d;
    }

    private static UIComponent[] iconsRow() {
        return java.util.Arrays.stream(dev.mwtty.mwui.component.display.Icon.Glyph.values())
            .map(g -> (UIComponent) new dev.mwtty.mwui.component.display.Icon(g, 14f))
            .toArray(UIComponent[]::new);
    }

    private static UIComponent section(String title, UIComponent... content) {
        Stack s = Stack.vertical().gap(6f);
        s.add(Label.muted(title));
        s.add(content);
        return s;
    }

    private static UIComponent row(UIComponent... items) {
        Stack s = Stack.horizontal().gap(8f);
        s.add(items);
        return s;
    }

    /** Sample annotated settings: the controls above are generated from this class. */
    @dev.mwtty.mwui.config.annotations.Category("Demo")
    public static class DemoConfig {
        @dev.mwtty.mwui.config.annotations.Toggle public boolean enabled = true;
        @dev.mwtty.mwui.config.annotations.Toggle @dev.mwtty.mwui.config.annotations.DependsOn("enabled") public boolean fancy = false;
        @dev.mwtty.mwui.config.annotations.Slider(min = 0, max = 100, step = 5) public int volume = 50;
        @dev.mwtty.mwui.config.annotations.NumberField(min = 0, max = 10, step = 0.5) public double speed = 2.5;
        @dev.mwtty.mwui.config.annotations.Text(maxLength = 12) public String nickname = "Steve";
        @dev.mwtty.mwui.config.annotations.Dropdown public dev.mwtty.mwui.component.button.Button.Size size = dev.mwtty.mwui.component.button.Button.Size.MD;
        @dev.mwtty.mwui.config.annotations.ColorOption public java.awt.Color tint = new java.awt.Color(0x3B82F6);
        @dev.mwtty.mwui.config.annotations.Keybinding public dev.mwtty.mwui.state.Keybind open = dev.mwtty.mwui.state.Keybind.key(gg.essential.universal.UKeyboard.KEY_G, false, false, false);
        // no description + a validation message: the name and the message must not overlap (conflicts with "open" on purpose)
        @dev.mwtty.mwui.config.annotations.Keybinding public dev.mwtty.mwui.state.Keybind pause = dev.mwtty.mwui.state.Keybind.key(gg.essential.universal.UKeyboard.KEY_G, false, false, false);
        @dev.mwtty.mwui.config.annotations.RangeOption(min = 0, max = 100) public dev.mwtty.mwui.state.Range band = new dev.mwtty.mwui.state.Range(20, 60);
        @dev.mwtty.mwui.config.annotations.ListOption public java.util.List<String> friends = java.util.List.of("Alex", "Sam");
    }
}
