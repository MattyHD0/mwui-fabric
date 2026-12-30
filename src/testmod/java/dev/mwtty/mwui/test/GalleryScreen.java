package dev.mwtty.mwui.test;

import dev.mwtty.mwui.component.button.Button;
import dev.mwtty.mwui.component.button.ButtonGroup;
import dev.mwtty.mwui.component.color.ColorPicker;
import dev.mwtty.mwui.component.color.ColorSwatch;
import dev.mwtty.mwui.component.display.Badge;
import dev.mwtty.mwui.component.display.Chip;
import dev.mwtty.mwui.component.display.Icon;
import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.component.display.Paragraph;
import dev.mwtty.mwui.component.feedback.Dialog;
import dev.mwtty.mwui.component.feedback.Popover;
import dev.mwtty.mwui.component.feedback.ProgressBar;
import dev.mwtty.mwui.component.feedback.Spinner;
import dev.mwtty.mwui.component.feedback.Toast;
import dev.mwtty.mwui.component.feedback.Toasts;
import dev.mwtty.mwui.component.hud.Gauge;
import dev.mwtty.mwui.component.hud.HudPanel;
import dev.mwtty.mwui.component.hud.LiveValue;
import dev.mwtty.mwui.component.input.KeybindInput;
import dev.mwtty.mwui.component.input.NumberInput;
import dev.mwtty.mwui.component.input.SearchBar;
import dev.mwtty.mwui.component.input.TextArea;
import dev.mwtty.mwui.component.input.TextInput;
import dev.mwtty.mwui.component.layout.Collapsible;
import dev.mwtty.mwui.component.layout.Divider;
import dev.mwtty.mwui.component.layout.Flow;
import dev.mwtty.mwui.component.layout.Grid;
import dev.mwtty.mwui.component.layout.Panel;
import dev.mwtty.mwui.component.layout.ScrollPanel;
import dev.mwtty.mwui.component.layout.Sidebar;
import dev.mwtty.mwui.component.layout.Stack;
import dev.mwtty.mwui.component.layout.Tabs;
import dev.mwtty.mwui.component.select.Dropdown;
import dev.mwtty.mwui.component.select.EnumCycler;
import dev.mwtty.mwui.component.select.ListEditor;
import dev.mwtty.mwui.component.select.MultiSelect;
import dev.mwtty.mwui.component.slider.RangeSlider;
import dev.mwtty.mwui.component.slider.Slider;
import dev.mwtty.mwui.component.toggle.Checkbox;
import dev.mwtty.mwui.component.toggle.RadioGroup;
import dev.mwtty.mwui.component.toggle.SegmentedControl;
import dev.mwtty.mwui.component.toggle.Toggle;
import dev.mwtty.mwui.config.ConfigCategory;
import dev.mwtty.mwui.config.ConfigSpec;
import dev.mwtty.mwui.config.Option;
import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.core.RoundedBox;
import dev.mwtty.mwui.core.Sizes;
import dev.mwtty.mwui.core.ThemeRoot;
import dev.mwtty.mwui.screen.MWScreen;
import dev.mwtty.mwui.screen.SettingRow;
import dev.mwtty.mwui.state.Keybind;
import dev.mwtty.mwui.state.Observable;
import dev.mwtty.mwui.theme.Themes;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.components.UIContainer;
import gg.essential.elementa.constraints.AdditiveConstraint;
import gg.essential.elementa.constraints.CenterConstraint;
import gg.essential.elementa.constraints.ChildBasedMaxSizeConstraint;
import gg.essential.elementa.constraints.ChildBasedSizeConstraint;
import gg.essential.elementa.constraints.CopyConstraintFloat;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;
import gg.essential.elementa.constraints.SiblingConstraint;
import gg.essential.universal.UKeyboard;
import gg.essential.universal.UResolution;
import net.minecraft.client.Minecraft;

import java.awt.Color;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Every component, live. Each tab groups related ones in cards laid out in columns, so that a whole tab fits in one
 * screenshot at 1600x900 and GUI scale 2; on smaller screens there are fewer columns and the tab scrolls.
 */
public class GalleryScreen extends MWScreen {
    static final List<String> TABS = List.of("Controls", "Text & selection", "Color & display", "Layout & overlays", "Generated config");

    private static final float GAP = 8f, HEADER_H = 20f, STRIP_H = 33f;
    private static final List<String> BIOMES = List.of("Plains", "Desert", "Forest", "Taiga", "Jungle", "Swamp",
        "Savanna", "Badlands", "Ocean", "Mountains", "Mushroom Fields", "Ice Spikes");

    private final ThemeRoot root = root();
    private final Label status = Label.muted("Change something to see its value here");
    private final Tabs tabs = new Tabs();
    private final Panel card = new Panel();
    private final int columns = Math.clamp(UResolution.getScaledWidth() / 230, 1, 3);
    private Dropdown<String> biome;

    public GalleryScreen() { this("Dark"); }

    /** @param themeName one of {@link Themes#ALL} */
    public GalleryScreen(String themeName) {
        super(Themes.ALL.get(themeName), null);

        card.shadow(true).fillToken(Tokens.BACKGROUND);
        card.getConstraints().setX(new CenterConstraint());
        card.getConstraints().setY(new CenterConstraint());
        card.getConstraints().setWidth(Sizes.relativeMinus(24f));
        card.getConstraints().setHeight(Sizes.relativeMinus(12f));
        root.addChild(card);

        Dropdown<String> themePicker = new Dropdown<>(List.copyOf(Themes.ALL.keySet()), themeName);
        themePicker.value().onChange(name -> root.setTheme(Themes.ALL.get(name)));
        Stack title = Stack.horizontal().gap(10f).add(Label.heading("MWUI gallery"), status);
        title.getConstraints().setY(new PixelConstraint(4f));
        themePicker.getConstraints().setX(new PixelConstraint(0f, true, false));
        themePicker.getConstraints().setWidth(new PixelConstraint(130f));
        tabs.getConstraints().setY(new PixelConstraint(HEADER_H));
        card.add(title, tabs, themePicker);

        UIComponent[] pages = {controls(), text(), display(), layout(), config()};
        for (int i = 0; i < pages.length; i++) tabs.addTab(TABS.get(i), pages[i]);
    }

    /** Which tab is shown, as an index of {@link #TABS}. */
    Observable<Integer> tab() { return tabs.selected(); }

    /** The dropdown with a search field, in the second tab. */
    Dropdown<String> searchable() { return biome; }

    // ---- tabs ----

    private UIComponent controls() {
        Button disabled = new Button("Disabled");
        disabled.setDisabled(true);
        Checkbox disabledBox = new Checkbox("Disabled", true);
        disabledBox.setDisabled(true);
        Toggle disabledToggle = new Toggle(true);
        disabledToggle.setDisabled(true);
        ProgressBar progress = wide(new ProgressBar(0.4f));

        return page(
            column(
                section("Button", flow(new Button("Primary").onClick(() -> status.setText("Primary clicked")),
                    new Button("Secondary", Button.Variant.SECONDARY), new Button("Outline", Button.Variant.OUTLINE),
                    new Button("Ghost", Button.Variant.GHOST), new Button("Danger", Button.Variant.DANGER), disabled)),
                section("Button sizes", row(new Button("Small").size(Button.Size.SM), new Button("Medium"), new Button("Large").size(Button.Size.LG))),
                section("Button with icon", flow(new Button("Settings", Button.Variant.SECONDARY).icon(Icon.Glyph.GEAR),
                    new Button("Add").icon(Icon.Glyph.PLUS), new Button("Search", Button.Variant.OUTLINE).icon(Icon.Glyph.SEARCH))),
                section("Button group", new ButtonGroup(new Button("One", Button.Variant.OUTLINE),
                    new Button("Two", Button.Variant.OUTLINE), new Button("Three", Button.Variant.OUTLINE)))),
            column(
                section("Checkbox", new Flow().gap(10f, 6f).add(watch("Checked", new Checkbox("On", true)), new Checkbox("Off", false),
                    new Checkbox("Some", false).setIndeterminate(true), disabledBox)),
                section("Toggle", row(watch("Toggle", new Toggle(true)), new Toggle(false), disabledToggle, Label.muted("On, off, disabled"))),
                section("Radio group", watch("Mode", new RadioGroup<>(List.of("Survival", "Creative", "Adventure"), "Survival"))),
                section("Segmented control", watch("Quality", new SegmentedControl<>(List.of("Low", "Medium", "High"), "Medium"))),
                section("Enum cycler", watch("Level", new EnumCycler<>(List.of("Low", "Medium", "High", "Ultra"), "High")))),
            column(
                section("Slider", watch("Volume", wide(new Slider(0, 1, 0.65, 0.05).showValue())),
                    watch("Count", wide(Slider.ofInt(0, 10, 3).showValue()))),
                section("Range slider", watch("Range", wide(new RangeSlider(0, 100, 20, 70, 1).showValue())),
                    watch("Band", wide(new RangeSlider(0, 100, 30, 60, 1).showThumbValues()))),
                section("Number input", watch("Size", new NumberInput(0, 100, 25, 0.5))),
                section("Progress bar", progress, row(
                    new Button("-10%", Button.Variant.OUTLINE).size(Button.Size.SM).onClick(() -> progress.setValue(progress.value().get() - 0.1f)),
                    new Button("+10%", Button.Variant.OUTLINE).size(Button.Size.SM).onClick(() -> progress.setValue(progress.value().get() + 0.1f)))),
                section("Spinner", row(new Spinner(), Label.muted("Loading...")))));
    }

    private UIComponent text() {
        TextInput name = wide(new TextInput("Player name").maxLength(16).validator(s -> s.isBlank() ? "Required" : null));
        name.setText("Steve");
        TextInput invalid = wide(new TextInput("Nickname").validator(s -> s.contains(" ") ? "No spaces" : null));
        invalid.setText("not valid");
        TextInput password = wide(TextInput.password("Password"));
        password.setText("creeper");
        TextInput off = wide(new TextInput("Disabled"));
        off.setDisabled(true);
        biome = watch("Biome", wide(new Dropdown<>(BIOMES, "Forest").searchable(true).placeholder("Biome")));

        return page(
            column(
                section("Text input", watch("Name", name), invalid, off),
                section("Password", password),
                section("Icon, prefix & suffix", wide(new TextInput("example.com").icon(Icon.Glyph.SEARCH).prefix("https://")),
                    wide(new TextInput("Width").suffix("px"))),
                section("Text area", wide(new TextArea(3).setText("Several lines.\nEnter adds a line.")))),
            column(
                section("Dropdown", watch("Size", wide(Dropdown.ofEnum(Button.Size.class, Button.Size.MD)))),
                section("Dropdown with search", biome),
                section("Dropdown with 500 items", wide(new Dropdown<>(IntStream.rangeClosed(1, 500).mapToObj(i -> "Option " + i).toList(), "Option 1")
                    .searchable(true))),
                section("Multi select", watch("Selected", new MultiSelect<>(BIOMES, List.of("Plains", "Forest", "Taiga"))))),
            column(
                section("Search bar", watch("Search", wide(new SearchBar()))),
                section("Keybind", watch("Keybind", new KeybindInput(Keybind.key(UKeyboard.KEY_K, false, false, false))),
                    new KeybindInput(Keybind.key(UKeyboard.KEY_G, true, true, false))),
                section("List editor", watch("List", new ListEditor(List.of("alpha", "beta", "gamma"))))));
    }

    private UIComponent display() {
        Chip removable = new Chip("Removable");
        removable.onRemove(() -> { status.setText("Chip removed"); removable.remove(); });
        double[] health = {0.8, 0.5, 0.2};

        return page(
            column(
                section("Color picker", watch("Color", new ColorPicker(new Color(0x3B82F6)))),
                section("Color swatch (opens the picker)", row(watch("Color", new ColorSwatch(new Color(0xEF4444))),
                    new ColorSwatch(new Color(0xF59E0B)), new ColorSwatch(new Color(0x22C55E)), new ColorSwatch(new Color(0x8B5CF6))))),
            column(
                section("Label", Label.heading("Heading"), new Label("Normal text"), Label.muted("Muted text"),
                    new Label("Accent color").color(Tokens.ACCENT)),
                section("Paragraph", new Paragraph("Wraps to the width of its parent, and takes \u00a7lbold\u00a7r, \u00a7oitalic\u00a7r and "
                    + "\u00a7nunderlined\u00a7r text.")),
                section("Badge", flow(new Badge("Neutral"), new Badge("New", Badge.Tone.PRIMARY), new Badge("OK", Badge.Tone.SUCCESS),
                    new Badge("Warn", Badge.Tone.WARNING), new Badge("Error", Badge.Tone.DANGER))),
                section("Chip", flow(new Chip("Plain"), removable))),
            column(
                section("Icon", flow(icons(8f)), flow(icons(12f))),
                section("HUD panel & live values", new HudPanel().add(
                    new LiveValue("FPS", () -> String.valueOf(Minecraft.getInstance().getFps()), 0.5f),
                    new LiveValue("Theme radius", () -> String.valueOf(Math.round(root.getTheme().get(Tokens.RADIUS_MD))), 0.5f))),
                section("Gauge", Arrays.stream(health).mapToObj(h -> new Gauge(() -> h).color(Tokens.SUCCESS)
                    .below(0.6f, Tokens.WARNING).below(0.3f, Tokens.DANGER).label(() -> Math.round(h * 20) + " HP")).toArray(UIComponent[]::new))));
    }

    private UIComponent layout() {
        Button dialog = new Button("Dialog", Button.Variant.DANGER);
        dialog.onClick(() -> Dialog.confirm(dialog, "Delete profile?", "This removes the profile and its settings. You cannot undo it.",
            "Delete", true, () -> Toasts.show(dialog, "Profile deleted", Toast.Type.DANGER)));

        ScrollPanel list = new ScrollPanel(0f);
        list.getConstraints().setWidth(new RelativeConstraint(1f));
        list.getConstraints().setHeight(new PixelConstraint(72f));
        Stack lines = Stack.vertical().gap(5f);
        lines.getConstraints().setWidth(Sizes.relativeMinus(12f));
        for (int i = 1; i <= 20; i++) lines.add(new Label("Row " + i));
        list.add(lines);

        return page(
            column(
                section("Tabs", new Tabs().addTab("General", new Label("General settings go here"))
                    .addTab("Video", new Label("Video settings go here")).addTab("Audio", new Label("Audio settings go here"))),
                section("Collapsible", new Collapsible("Open", true).content(new Label("Hidden option"), new Toggle(false)),
                    new Collapsible("Closed", false).content(new Label("Another one"))),
                section("Divider", new Label("Above"), new Divider(), new Label("Below"))),
            column(
                section("Sidebar", sidebar()),
                section("Scroll panel", list)),
            column(
                section("Grid", new Grid(3).gap(6f).add(IntStream.rangeClosed(1, 6)
                    .mapToObj(i -> new Button("Cell " + i, i <= 3 ? Button.Variant.SECONDARY : Button.Variant.OUTLINE)).toArray(UIComponent[]::new))),
                section("Flow", flow(BIOMES.stream().limit(6).map(Chip::new).toArray(UIComponent[]::new))),
                section("Overlays", flow(new Button("Tooltip", Button.Variant.OUTLINE).tooltip("Tooltips follow the theme too"), popover(), dialog)),
                section("Toasts", flow(toast("Info", "Saved your settings", Toast.Type.INFO), toast("Success", "Config exported to disk", Toast.Type.SUCCESS),
                    toast("Warning", "Restart to apply the changes", Toast.Type.WARNING), toast("Danger", "Could not reach the server", Toast.Type.DANGER)))));
    }

    /** The rows that {@code ConfigScreen} makes out of {@link DemoConfig}, in columns. */
    private UIComponent config() {
        ConfigSpec spec = DemoSettings.spec();
        List<? extends Option<?>> options = spec.categories().stream().map(ConfigCategory::options).flatMap(List::stream).toList();
        int shown = Math.min(columns, 2);
        UIComponent[][] rows = new UIComponent[shown][];
        for (int c = 0; c < shown; c++) {
            // rounded up: the last rows are the tallest
            rows[c] = options.subList(Math.ceilDiv(options.size() * c, shown), Math.ceilDiv(options.size() * (c + 1), shown)).stream()
                .map(SettingRow::new).toArray(UIComponent[]::new);
        }
        UIComponent[] last = Arrays.copyOf(rows[shown - 1], rows[shown - 1].length + 1);
        last[last.length - 1] = new Button("Reset all", Button.Variant.OUTLINE).size(Button.Size.SM).onClick(spec::resetAll);
        rows[shown - 1] = last;
        return page(rows);
    }

    // ---- pieces ----

    private UIComponent sidebar() {
        Sidebar sidebar = new Sidebar(List.of("General", "Video", "Audio", "Controls"), 1);
        sidebar.selected().onChange(i -> status.setText("Category #" + i));
        return sidebar;
    }

    /** Opens a popover whose button switches the theme while the popover stays open. */
    private UIComponent popover() {
        Button open = new Button("Popover", Button.Variant.OUTLINE);
        Popover pop = new Popover().size(140f, 60f);
        List<String> names = List.copyOf(Themes.ALL.keySet());
        int[] index = {0};
        pop.add(Stack.vertical().gap(8f).add(new Label("Popover content"), new Button("Next theme").onClick(() -> {
            index[0] = (index[0] + 1) % names.size();
            root.setTheme(Themes.ALL.get(names.get(index[0])));
        })));
        return open.onClick(() -> pop.show(open));
    }

    private Button toast(String name, String message, Toast.Type type) {
        return new Button(name, Button.Variant.SECONDARY).size(Button.Size.SM).onClick(() -> Toasts.show(root, message, type));
    }

    private static UIComponent[] icons(float size) {
        return Arrays.stream(Icon.Glyph.values()).map(g -> new Icon(g, size)).toArray(UIComponent[]::new);
    }

    /** Shows the value of a control in the header whenever it changes. */
    private <C extends MWComponent> C watch(String name, C control) {
        Observable<?> value = switch (control) {
            case Checkbox c -> c.value();
            case Toggle c -> c.value();
            case RadioGroup<?> c -> c.value();
            case SegmentedControl<?> c -> c.value();
            case EnumCycler<?> c -> c.value();
            case Slider c -> c.value();
            case RangeSlider c -> c.value();
            case NumberInput c -> c.value();
            case TextInput c -> c.value();
            case Dropdown<?> c -> c.value();
            case MultiSelect<?> c -> c.value();
            case ListEditor c -> c.value();
            case KeybindInput c -> c.value();
            case ColorPicker c -> c.value();
            case ColorSwatch c -> c.value();
            default -> throw new IllegalArgumentException(control.getClass().getName());
        };
        value.onChange(v -> status.setText(name + " = " + switch (v) {
            case Color c -> String.format("#%08X", c.getRGB());
            case Keybind k -> k.displayName();
            default -> v;
        }));
        return control;
    }

    // ---- layout ----

    private static <C extends UIComponent> C wide(C c) {
        c.getConstraints().setWidth(new RelativeConstraint(1f));
        return c;
    }

    private static UIComponent row(UIComponent... items) { return Stack.horizontal().gap(6f).add(items); }

    private static UIComponent flow(UIComponent... items) { return new Flow().gap(6f, 6f).add(items); }

    private static UIComponent[] column(UIComponent... sections) { return sections; }

    private UIComponent page(UIComponent[]... content) { return scroll(columns(content)); }

    /** Side by side in equal widths; what does not fit in {@link #columns} goes below, shared out between them. */
    private UIComponent columns(UIComponent[]... content) {
        int shown = Math.min(columns, content.length);
        UIContainer all = wide(new UIContainer());
        all.getConstraints().setHeight(new ChildBasedMaxSizeConstraint());
        Stack[] stacks = new Stack[shown];
        for (int i = 0; i < shown; i++) {
            UIContainer slot = new UIContainer();
            slot.getConstraints().setX(i == 0 ? new PixelConstraint(0f) : new SiblingConstraint(GAP));
            slot.getConstraints().setWidth(new AdditiveConstraint(new RelativeConstraint(1f / shown), new PixelConstraint(-GAP * (shown - 1) / shown)));
            slot.getConstraints().setHeight(new ChildBasedSizeConstraint());
            slot.addChild(stacks[i] = Stack.vertical().gap(GAP).add(content[i]));
            all.addChild(slot);
        }
        int next = 0;
        for (int i = shown; i < content.length; i++) for (UIComponent c : content[i]) stacks[next++ % shown].add(c);
        return all;
    }

    /** As tall as what the header and the tab strip leave free in the card. */
    private UIComponent scroll(UIComponent content) {
        ScrollPanel scroll = wide(new ScrollPanel(0f));
        CopyConstraintFloat free = new CopyConstraintFloat();
        free.setConstrainTo(card.body());
        scroll.getConstraints().setHeight(new AdditiveConstraint(free, new PixelConstraint(-HEADER_H - STRIP_H)));
        content.getConstraints().setWidth(Sizes.relativeMinus(10f));
        return scroll.add(content);
    }

    /** A titled card that is as tall as its content. */
    static UIComponent section(String title, UIComponent... content) {
        float pad = 8f;
        RoundedBox box = wide(new RoundedBox().radiusToken(Tokens.RADIUS_LG));
        Stack body = Stack.vertical().gap(6f).add(Label.muted(title)).add(content);
        body.getConstraints().setX(new PixelConstraint(pad));
        body.getConstraints().setY(new PixelConstraint(pad));
        body.getConstraints().setWidth(Sizes.relativeMinus(2f * pad));
        box.content().addChild(body);
        CopyConstraintFloat height = new CopyConstraintFloat();
        height.setConstrainTo(body);
        box.getConstraints().setHeight(new AdditiveConstraint(height, new PixelConstraint(2f * pad + 2f)));
        return box;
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
