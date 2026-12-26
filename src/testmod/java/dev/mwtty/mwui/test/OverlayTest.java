package dev.mwtty.mwui.test;

import dev.mwtty.mwui.component.color.ColorSwatch;
import dev.mwtty.mwui.component.display.Chip;
import dev.mwtty.mwui.component.display.Icon;
import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.component.feedback.OverlayBox;
import dev.mwtty.mwui.component.feedback.Tooltip;
import dev.mwtty.mwui.component.input.NumberInput;
import dev.mwtty.mwui.component.input.SearchBar;
import dev.mwtty.mwui.component.input.TextInput;
import dev.mwtty.mwui.component.layout.Collapsible;
import dev.mwtty.mwui.component.layout.Stack;
import dev.mwtty.mwui.component.select.Dropdown;
import dev.mwtty.mwui.component.select.EnumCycler;
import dev.mwtty.mwui.component.select.ListEditor;
import dev.mwtty.mwui.component.select.MultiSelect;
import dev.mwtty.mwui.component.toggle.Checkbox;
import dev.mwtty.mwui.component.toggle.Toggle;
import dev.mwtty.mwui.config.Option;
import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.icon.IconSet;
import dev.mwtty.mwui.screen.ConfigScreen;
import dev.mwtty.mwui.screen.MWScreen;
import dev.mwtty.mwui.theme.Themes;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.universal.UKeyboard;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.Color;
import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.stream.IntStream;

/**
 * What happens to an open popover when the screen changes under it, and to config screens once closed, checked in a
 * real client with {@code ./gradlew runOverlayTest}. Each step runs a few ticks after the previous one.
 */
final class OverlayTest {
    private static final Logger LOG = LoggerFactory.getLogger("mwui-overlay-test");
    private static final int TICKS_PER_STEP = 8;
    private static final List<String> FEW = List.of("Apple", "Banana", "Cherry");
    private static final List<String> MANY = IntStream.rangeClosed(1, 500).mapToObj(i -> "Item " + i).toList();

    private static final Deque<Runnable> steps = new ArrayDeque<>();
    private static boolean pending = Boolean.getBoolean("mwui.overlaytest");
    private static int wait = 40;
    private static MWScreen screen;
    private static Stack column, group;
    private static String test;

    private OverlayTest() {}

    static void tick(Minecraft mc) {
        if (!pending || mc.gui.overlay() != null || --wait > 0) return;
        wait = TICKS_PER_STEP;
        try {
            if (screen == null) {
                LiveTests.useStandardScreen(mc);
                addTests();
                showColumn();
                return;
            }
            check(mc.gui.screen() == screen && !screen.getWindow().getHasErrored(), "the screen keeps drawing");
            Runnable step = steps.poll();
            if (step != null) {
                step.run();
                return;
            }
            LOG.info("OVERLAYTEST,PASSED");
        } catch (RuntimeException e) {
            LOG.error("OVERLAYTEST,FAILED,{}", test, e);
        }
        pending = false;
        mc.stop();
    }

    /** An empty screen with a column for the controls under test. */
    private static void showColumn() {
        MWScreen next = new MWScreen(Themes.DARK, null);
        column = Stack.vertical().gap(6f);
        column.getConstraints().setX(new PixelConstraint(20f));
        column.getConstraints().setY(new PixelConstraint(20f));
        next.root().addChild(column);
        show(next);
    }

    /** Opens something and checks that nothing in it moves or changes size after it is first drawn. */
    private static void steady(String name, Runnable open) {
        steps.add(() -> {
            test = "first frames of " + name;
            LOG.info("OVERLAYTEST,running,{}", test);
            FirstFrames.start();
            open.run();
        });
        steps.add(() -> { });
        steps.add(() -> {
            List<String> changes = FirstFrames.stop();
            changes.forEach(c -> LOG.info("OVERLAYTEST,flicker,{},{}", name, c));
            check(changes.isEmpty(), changes.size() + " components flicker when they appear in " + name);
            while (screen.root().closeTopOverlay()) { }
        });
        steps.add(() -> { });
    }

    private static void addFirstFrameTests() {
        steady("gallery", () -> show(new GalleryScreen()));
        for (int i = 1; i < GalleryScreen.TABS.size(); i++) {
            int tab = i;
            steady("gallery tab " + GalleryScreen.TABS.get(i), () -> ((GalleryScreen) screen).tab().set(tab));
        }
        steady("themes", () -> show(new ThemeDemoScreen()));
        steady("config", () -> show(configScreen()));
        steady("HUD editor", () -> show((MWScreen) DemoHud.MAIN.editor(null)));
        Dropdown<String> plain = new Dropdown<>(FEW, "Banana"), search = new Dropdown<>(MANY, "Item 7").searchable(true);
        MultiSelect<String> multi = new MultiSelect<>(FEW, List.of("Apple"));
        ColorSwatch swatch = new ColorSwatch(Color.RED);
        steady("controls", () -> {
            MWScreen s = new MWScreen(Themes.DARK, null);
            Stack all = Stack.vertical().gap(6f).add(plain, search, multi, swatch);
            all.getConstraints().setX(new PixelConstraint(20f));
            all.getConstraints().setY(new PixelConstraint(20f));
            s.root().addChild(all);
            show(s);
        });
        steady("dropdown list", () -> press(plain));
        steady("search list", () -> press(search));
        steady("multi select list", () -> press(adder(multi)));
        steady("color picker", () -> press(swatch));
        steady("tooltip", () -> new Tooltip("A hint about this").show(plain));
        steady("toast", () -> dev.mwtty.mwui.component.feedback.Toasts.show(plain, "Saved", dev.mwtty.mwui.component.feedback.Toast.Type.SUCCESS, 1f));
        steady("dialog", () -> dev.mwtty.mwui.component.feedback.Dialog.confirm(plain, "Delete", "This text is long enough to need a second line inside of the dialog box.", "Delete", true, () -> { }));
        steady("items added later", () -> multi.value().set(List.of("Apple", "Banana", "Cherry")));
    }

    /** Every control with an icon, saved to run/overlay-test/screenshots/icons-*.png. */
    private static void addIconShots() {
        var themes = new java.util.LinkedHashMap<>(Themes.ALL);
        themes.put("Dark minecraft", Themes.DARK.with(Tokens.ICONS, IconSet.MINECRAFT));
        themes.put("Light minecraft", Themes.LIGHT.with(Tokens.ICONS, IconSet.MINECRAFT));
        themes.forEach((name, theme) -> {
            steps.add(() -> {
                test = "icons in " + name;
                show(iconScreen(theme));
            });
            steps.add(() -> { });
            steps.add(() -> grab("icons-" + name));
        });
    }

    private static void grab(String name) {
        Minecraft mc = Minecraft.getInstance();
        net.minecraft.client.Screenshot.grab(mc.gameDirectory, name.toLowerCase(java.util.Locale.ROOT).replace(' ', '-') + ".png",
            mc.gameRenderer.mainRenderTarget(), 1, message -> { });
    }

    /** Text in each font: the cursor of the inputs goes after the text as it is drawn, and missing fonts fall back. */
    private static void addFontTests() {
        var gg = dev.mwtty.mwui.font.FontFamily.SANS;
        var missing = dev.mwtty.mwui.font.FontFamily.of("no-such-font.ttf", "/assets/none/font.ttf");
        var second = dev.mwtty.mwui.font.FontFamily.of("no-such-font.ttf", "arial.ttf", "DejaVuSans.ttf");
        steps.add(() -> {
            test = "font fallback";
            LOG.info("OVERLAYTEST,running,{}", test);
            var vanilla = dev.mwtty.mwui.font.FontFamily.MINECRAFT.provider();
            check(missing.provider() == vanilla, "the font of Minecraft when there is no other");
            check(missing.width("iiii") == vanilla.getStringWidth("iiii", 10f), "and its widths");
            check(second.provider() != vanilla, "the second font when the first is missing");
            check(gg.width("\u00a7cabc") == gg.width("abc"), "formatting codes have no width");
        });
        var themes = new java.util.LinkedHashMap<String, dev.mwtty.mwui.theme.Theme>();
        themes.put("Dark", Themes.DARK);
        themes.put("Light", Themes.LIGHT);
        themes.put("Minecraftly", Themes.MINECRAFTLY);
        themes.put("Pastel Bubble", Themes.PASTEL_BUBBLE);
        themes.put("Second font", Themes.ONYX.with(Tokens.FONT, second));
        themes.forEach((name, theme) -> {
            TextInput field = new TextInput("placeholder");
            dev.mwtty.mwui.component.input.TextArea area = new dev.mwtty.mwui.component.input.TextArea(4);
            steps.add(() -> {
                test = "font in " + name;
                LOG.info("OVERLAYTEST,running,{}", test);
                show(fontScreen(theme, field, area));
                field.setText("Willing filly \u00f1\u00c1\u65e5\u672c");
                area.setText("The quick brown fox jumps over the lazy dog, then it wraps here.\nSecond line");
            });
            steps.add(() -> field.requestFocus());
            steps.add(() -> {
                cursorAt(field.input(), theme.get(Tokens.FONT).width(field.getText()), name);
                grab("font-" + name);
                area.requestFocus();
            });
            steps.add(() -> {
                grab("font-" + name + "-later");
            });
            steps.add(() -> {
                cursorAt(area.input(), theme.get(Tokens.FONT).width("Second line"), name + " area");
                screen.root().setTheme(theme.with(Tokens.FONT, theme == Themes.MINECRAFTLY ? gg : dev.mwtty.mwui.font.FontFamily.MINECRAFT));
            });
            steps.add(() -> { });
            steps.add(() -> grab("font-" + name + "-swapped"));
            steps.add(() -> {
                show(new GalleryScreen());
                screen.root().setTheme(theme);
            });
            steps.add(() -> { });
            steps.add(() -> {
                grab("gallery-" + name);
                fitsText(screen.root(), dev.mwtty.mwui.core.TextStyle.displayFont(theme));
            });
        });
    }

    /** Every button is as wide as its text needs in the new font. */
    private static void fitsText(UIComponent c, dev.mwtty.mwui.font.FontFamily font) {
        if (c instanceof dev.mwtty.mwui.component.button.Button b) {
            Label label = find(b, Label.class);
            float text = font.width(label.getText());
            LOG.info("OVERLAYTEST,button,{},text {},label {},button {}", label.getText(), text, label.getWidth(), b.getWidth());
            check(Math.abs(label.getWidth() - text) <= 0.5f, "'" + label.getText() + "' measured in the font of the theme");
        }
        for (UIComponent child : c.getChildren()) fitsText(child, font);
    }

    private static void cursorAt(UIComponent input, float width, String name) {
        UIComponent cursor = input.getChildren().getFirst();
        float at = cursor.getLeft() - input.getLeft();
        LOG.info("OVERLAYTEST,cursor,{},{} of {}", name, at, width);
        check(Math.abs(at - width) < 1.5f, "cursor at the end of the text, " + width + " and not " + at);
    }

    private static MWScreen fontScreen(dev.mwtty.mwui.theme.Theme theme, TextInput field, UIComponent area) {
        MWScreen s = new MWScreen(theme, null);
        var paragraph = new dev.mwtty.mwui.component.display.Paragraph("A paragraph long enough to need more than one line in this narrow column, "
            + "with \u00a7cred\u00a7r, \u00a7lbold\u00a7r, \u00a7oitalic\u00a7r, \u00a7nunderline\u00a7r and \u00a7mstrike\u00a7r words.");
        Stack all = Stack.vertical().gap(6f).add(Label.heading("Heading with gjpqy"), new Label("Pi\u00f1ata \u00c1rbol \u00bfQu\u00e9? 0123456789 \u65e5\u672c\u8a9e \u2603 \u2605"),
            Label.muted("Muted text"), new Label("Before \u00a7kobfuscated will \u2605\u65e5\u00a7r after").shadow(true), new Label("With shadow").shadow(true), Stack.horizontal().gap(8f).add(
                new dev.mwtty.mwui.component.button.Button("Save changes"), new Toggle(true), new Chip("Chip").onRemove(() -> { }), new EnumCycler<>(FEW, "Banana")),
            field, area, new dev.mwtty.mwui.component.slider.Slider(0, 10, 4, 1));
        Stack narrow = Stack.vertical().add(paragraph);
        narrow.getConstraints().setWidth(new PixelConstraint(200f));
        all.add(narrow);
        all.getConstraints().setX(new PixelConstraint(20f));
        all.getConstraints().setY(new PixelConstraint(12f));
        s.root().addChild(all);
        return s;
    }

    private static MWScreen iconScreen(dev.mwtty.mwui.theme.Theme theme) {
        MWScreen s = new MWScreen(theme, null);
        Stack all = Stack.vertical().gap(6f);
        for (float size : new float[] {8f, 15f, 24f}) {
            Stack icons = Stack.horizontal().gap(6f);
            for (Icon.Glyph g : Icon.Glyph.values()) icons.add(new Icon(g, size));
            all.add(icons);
        }
        Checkbox off = new Checkbox("Disabled", true);
        off.setDisabled(true);
        TextInput field = new TextInput("address").icon(Icon.Glyph.SEARCH);
        SearchBar search = new SearchBar();
        search.setText("text");
        all.add(Stack.horizontal().gap(8f).add(new Checkbox("On", true), new Checkbox("Off", false), new Checkbox("Some", false).setIndeterminate(true), off),
            Stack.horizontal().gap(8f).add(new Dropdown<>(FEW, "Banana"), NumberInput.ofInt(0, 20, 12), new EnumCycler<>(FEW, "Apple")),
            Stack.horizontal().gap(8f).add(field, search, new Chip("Chip").onRemove(() -> { })),
            new ListEditor(FEW));
        for (boolean open : new boolean[] {false, true}) {
            Collapsible c = new Collapsible(open ? "Open" : "Closed", open);
            c.getConstraints().setWidth(new PixelConstraint(120f));
            all.add(c);
        }
        all.getConstraints().setX(new PixelConstraint(20f));
        all.getConstraints().setY(new PixelConstraint(12f));
        s.root().addChild(all);
        return s;
    }

    private static void addTests() {
        addFirstFrameTests();
        addIconShots();
        addFontTests();
        steps.add(() -> showColumn());
        removedWhileOpen("dropdown", new Dropdown<>(FEW, null).searchable(true));
        removedWhileOpen("plain dropdown", new Dropdown<>(FEW, null));
        removedWhileOpen("color swatch", new ColorSwatch(Color.RED));

        Dropdown<String> fading = new Dropdown<>(FEW, null);
        start("removed while closing", fading);
        steps.add(() -> press(fading));
        steps.add(() -> {
            screen.root().closeTopOverlay();
            column.removeChild(group);
        });
        steps.add(() -> check(overlays() == 0, "popover detached"));

        Tooltip tooltip = new Tooltip("hint");
        Label owner = new Label("owner");
        start("tooltip", owner);
        steps.add(() -> tooltip.show(owner));
        steps.add(() -> {
            check(overlays() == 1, "tooltip shown");
            column.removeChild(group);
        });
        steps.add(() -> check(!tooltip.isOpen() && overlays() == 0, "tooltip closed with its owner"));

        MultiSelect<String> select = new MultiSelect<>(List.of(), List.of("Saved"));
        start("multi select filled while open", select);
        steps.add(() -> press(adder(select)));
        steps.add(() -> {
            check(adder(select).isOpen(), "list open");
            select.setItems(MANY);
        });
        steps.add(() -> {
            check(adder(select).isOpen() && shows("Item 1"), "new items shown in the open list");
            check(!search().isFocused() && !search().input().isActive(), "search not focused on open");
            screen.onKeyPressed(0, '4', null);
        });
        steps.add(() -> {
            check(search().getText().equals("4") && search().input().isActive(), "typing goes to the search");
            screen.onKeyPressed(0, '2', null);
        });
        steps.add(() -> {
            check(search().getText().equals("42") && search().input().getText().equals("42"), "and continues there");
            check(shows("Item 42") && !shows("Item 1"), "list filtered");
            select.setItems(MANY.subList(0, 100));
        });
        steps.add(() -> {
            check(search().getText().equals("42") && shows("Item 42") && !shows("Item 142"), "filter kept with new items");
            screen.onKeyPressed(UKeyboard.KEY_ENTER, '\0', null);
        });
        steps.add(() -> {
            check(select.value().get().equals(List.of("Saved", "Item 42")), "picked");
            check(!adder(select).isOpen() && overlays() == 0, "list closed");
            select.setItems(List.of());
            press(adder(select));
        });
        steps.add(() -> {
            check(adder(select).isOpen() && search().getText().isEmpty(), "reopened empty");
            select.setItems(MANY);
            select.setItems(FEW);
        });
        steps.add(() -> {
            check(shows("Cherry"), "last items win");
            column.removeChild(group);
        });
        steps.add(() -> check(overlays() == 0, "popover detached"));

        narrowRows();
        sections(false);
        sections(true);
        configScreens();
        rememberedView(false, false);
        rememberedView(true, false);
        rememberedView(false, true);
        rememberedView(true, true);
        rememberedState(false);
        rememberedState(true);
        rememberedParts();
    }

    /** Controls on a line of their own do not reach Reset, and only the track of a slider moves it. */
    private static void narrowRows() {
        for (int scale : new int[] {2, 3, 4}) {
            for (int start : new int[] {0, 100, -100}) {
                var spec = dev.mwtty.mwui.config.ConfigSpec.create("narrow");
                spec.category("Dark Mode", c -> c.section("s", "Section", s -> {
                    s.intSlider("slider", start, -100, 100).description("A description");
                    s.range("range", new dev.mwtty.mwui.state.Range(-100, 100), -100, 100, 1);
                    s.text("text", "text");
                    s.dropdown("choice", "Apple", FEW);
                    s.toggle("toggle", true);
                }));
                Option<Integer> value = spec.get("slider");
                steps.add(() -> {
                    test = "narrow rows, scale " + scale + ", value " + start;
                    LOG.info("OVERLAYTEST,running,{}", test);
                    Minecraft.getInstance().getWindow().setWindowed(1280, scale == 4 ? 960 : 720); // 4 needs that height
                    Minecraft.getInstance().options.guiScale().set(scale);
                    Minecraft.getInstance().resizeGui();
                    show(ConfigScreen.of(spec, null, null));
                });
                steps.add(() -> {
                    Minecraft.getInstance().resizeGui();
                    find(screen.root(), Collapsible.class).open().set(true);
                });
                steps.add(() -> { });
                steps.add(() -> {
                    check(Minecraft.getInstance().getWindow().getGuiScale() == scale, "GUI scale " + scale);
                    grab("narrow-" + scale + "-" + start);
                    rows(screen.root(), row -> {
                        var reset = find(row, dev.mwtty.mwui.component.button.Button.class);
                        UIComponent control = row.content().getChildren().get(2);
                        LOG.info("OVERLAYTEST,row,{},width {},control {},{} px before Reset", row.option().id(), row.getWidth(),
                            control.getWidth(), reset.getLeft() - control.getRight());
                        check(control.getRight() <= reset.getLeft(), row.option().id() + " does not reach Reset");
                        check(near(row.content().getRight() - control.getRight(), 62f), row.option().id() + " on the right, next to Reset");
                        if (row.content().getWidth() >= 331f) check(control.getTop() < row.getTop() + 20f, row.option().id() + " beside its text");
                    });
                    var slider = find(screen.root(), dev.mwtty.mwui.component.slider.Slider.class);
                    float y = (slider.getTop() + slider.getBottom()) / 2f, left = slider.getLeft();
                    float track = slider.getChildren().getFirst().getRight();
                    UIComponent number = find(slider, Label.class);
                    check(near(number.getRight(), slider.getRight()), "value on the right");
                    float gap = number.getLeft() - track;
                    check(start == -100 ? Math.abs(gap - 8f) <= 1f : gap >= 7f, "the track leaves room for the widest value only, not " + gap);
                    click(track + 4f, y);
                    check(value.get() == start, "a click between the track and the value does nothing");
                    click(slider.getRight() - 2f, y);
                    check(value.get() == start, "nor one on the value");
                    HudTest.point(Minecraft.getInstance(), (left + track) / 2f, y);
                });
                // with the real mouse: Elementa reads where it is while dragging
                steps.add(() -> HudTest.button(Minecraft.getInstance(), true));
                steps.add(() -> {
                    var slider = find(screen.root(), dev.mwtty.mwui.component.slider.Slider.class);
                    check(slider.isDragging(), "the track starts a drag");
                    HudTest.point(Minecraft.getInstance(), slider.getRight() + 10f, (slider.getTop() + slider.getBottom()) / 2f);
                });
                steps.add(() -> {
                    check(value.get() == 100, "dragged to the maximum, not " + value.get());
                    var slider = find(screen.root(), dev.mwtty.mwui.component.slider.Slider.class);
                    HudTest.point(Minecraft.getInstance(), slider.getLeft() - 5f, (slider.getTop() + slider.getBottom()) / 2f);
                });
                steps.add(() -> {
                    check(value.get() == -100, "dragged to the minimum, not " + value.get());
                    HudTest.button(Minecraft.getInstance(), false);
                });
            }
        }
        steps.add(() -> {
            test = "rows after narrow ones";
            Minecraft.getInstance().getWindow().setWindowed(1280, 720);
            LiveTests.useStandardScreen(Minecraft.getInstance());
        });
        steps.add(() -> LiveTests.useStandardScreen(Minecraft.getInstance()));
        steps.add(() -> { });
        steps.add(() -> rows(screen.root(), row -> {
            if (row.option().id().equals("slider")) check(near(row.content().getChildren().get(2).getWidth(), 162f), "wide again, beside its text");
        }));
    }

    private static void click(float x, float y) {
        screen.getWindow().mouseClick(x, y, 0);
        screen.getWindow().mouseRelease();
    }

    private static void rows(UIComponent c, java.util.function.Consumer<dev.mwtty.mwui.screen.SettingRow> action) {
        if (c instanceof dev.mwtty.mwui.screen.SettingRow row) action.accept(row);
        for (UIComponent child : c.getChildren()) rows(child, action);
    }

    private static List<String> rowIds() {
        List<String> ids = new ArrayList<>();
        rows(screen.root(), row -> ids.add(row.option().id()));
        return ids;
    }

    /** Sections of a config screen: opening, searching, options that depend on others, Discard and Reset all. */
    private static void sections(boolean remember) {
        var spec = dev.mwtty.mwui.config.ConfigSpec.create("sections").rememberState(remember);
        spec.category("Only", c -> {
            c.toggle("before", true);
            c.section("colors", "Colors", "What the section is about", s -> {
                Option<Boolean> on = s.toggle("on", true);
                s.toggle("grey", true).dependsOn(on, v -> v);
                s.toggle("hidden", true).dependsOn(on, v -> v).hideWhenDisabled(true);
            });
            c.section("empty", "Empty", s -> { });
            c.toggle("after", true);
        });
        List<String> closed = List.of("before", "after"), all = List.of("before", "on", "grey", "hidden", "after");
        steps.add(() -> {
            test = "sections, remember " + remember;
            LOG.info("OVERLAYTEST,running,{}", test);
            show(ConfigScreen.of(spec, null, null));
        });
        steps.add(() -> { });
        steps.add(() -> {
            check(rowIds().equals(closed) && shows("Colors") && !shows("Empty"), "closed at first: " + rowIds());
            grab("sections-closed");
            // near its bottom left corner, far from the text and the arrow; the cursor is what makes it a click
            MWComponent header = (MWComponent) find(screen.root(), Collapsible.class).getChildren().getFirst();
            HudTest.point(Minecraft.getInstance(), header.getLeft() + 5f, header.getBottom() - 4f);
        });
        steps.add(() -> HudTest.button(Minecraft.getInstance(), true));
        steps.add(() -> HudTest.button(Minecraft.getInstance(), false));
        steps.add(() -> { });
        steps.add(() -> {
            check(rowIds().equals(all), "a click anywhere on the header opens it: " + rowIds());
            UIComponent[] first = new UIComponent[2];
            rows(screen.root(), row -> {
                if (row.option().id().equals("before")) first[0] = row;
                if (row.option().id().equals("on")) first[1] = row;
            });
            check(near(first[1].getLeft() - first[0].getLeft(), 14f), "options indented");
            grab("sections-open");
            spec.<Boolean>get("on").set(false);
        });
        steps.add(() -> { });
        steps.add(() -> {
            check(rowIds().equals(List.of("before", "on", "grey", "after")), "still open, without the hidden one: " + rowIds());
            grab("sections-grey");
            press((MWComponent) find(screen.root(), Collapsible.class).getChildren().getFirst());
        });
        steps.add(() -> { });
        steps.add(() -> {
            check(rowIds().equals(closed), "the keyboard closes it");
            find(screen.root(), SearchBar.class).value().set("grey");
        });
        steps.add(() -> { });
        steps.add(() -> {
            check(rowIds().equals(List.of("grey")), "the search finds options of closed sections: " + rowIds());
            find(screen.root(), SearchBar.class).value().set("colors");
        });
        steps.add(() -> { });
        steps.add(() -> {
            check(rowIds().equals(List.of("on", "grey")), "and the name of the section: " + rowIds());
            find(screen.root(), SearchBar.class).value().set("");
        });
        steps.add(() -> { });
        steps.add(() -> {
            check(rowIds().equals(closed), "closed after the search");
            press((MWComponent) find(screen.root(), Collapsible.class).getChildren().getFirst());
        });
        steps.add(() -> press(button(screen.root(), "Discard")));
        steps.add(() -> { });
        steps.add(() -> {
            check(rowIds().equals(all), "Discard puts the option back and leaves the section open: " + rowIds());
            spec.<Boolean>get("on").set(false);
            spec.resetAll();
        });
        steps.add(() -> { });
        steps.add(() -> {
            check(rowIds().equals(all), "and so does Reset all");
            show(new MWScreen());
        });
        steps.add(() -> {
            FirstFrames.start();
            show(ConfigScreen.of(spec, null, null));
        });
        steps.add(() -> { });
        steps.add(() -> {
            List<String> changes = FirstFrames.stop();
            changes.forEach(c -> LOG.info("OVERLAYTEST,flicker,{},{}", test, c));
            check(changes.isEmpty(), "no flicker");
            check(rowIds().equals(remember ? all : closed), "opens as it was left only if asked to: " + rowIds());
        });
    }

    private static dev.mwtty.mwui.component.button.Button button(UIComponent c, String text) {
        if (c instanceof dev.mwtty.mwui.component.button.Button b && shows(b, text)) return b;
        for (UIComponent child : c.getChildren()) {
            var found = button(child, text);
            if (found != null) return found;
        }
        return null;
    }

    private record Nested(String value) { }

    /** A config screen with a custom control that has sections and tabs inside one another. */
    private static void rememberedState(boolean on) {
        dev.mwtty.mwui.config.ControlRegistry.register(new dev.mwtty.mwui.config.ControlRegistry.Factory() {
            @Override public boolean supports(Option<?> o) { return o.type() == Nested.class; }
            @Override public MWComponent create(Option<?> o) {
                Collapsible inner = new Collapsible("Inner", false).content(new Label("Deep"));
                var tabs = new dev.mwtty.mwui.component.layout.Tabs().addTab("A", new Label("Page A")).addTab("B", inner);
                inner.getConstraints().setWidth(new PixelConstraint(120f));
                tabs.getConstraints().setWidth(new PixelConstraint(160f));
                Collapsible outer = new Collapsible("Outer", false).content(tabs);
                outer.getConstraints().setWidth(new PixelConstraint(200f));
                return outer;
            }
        });
        var spec = dev.mwtty.mwui.config.ConfigSpec.create("state").rememberState(on);
        spec.category("Only", c -> {
            c.add(new Option<>("nested", Nested.class, new Nested("")));
            c.toggle("other", true);
        });
        steps.add(() -> {
            test = "remember state " + on;
            LOG.info("OVERLAYTEST,running,{}", test);
            show(ConfigScreen.of(spec, null, null));
        });
        steps.add(() -> find(screen.root(), Collapsible.class).open().set(true));
        steps.add(() -> find(screen.root(), dev.mwtty.mwui.component.layout.Tabs.class).selected().set(1));
        steps.add(() -> find(find(screen.root(), dev.mwtty.mwui.component.layout.Tabs.class), Collapsible.class).open().set(true));
        steps.add(() -> {
            check(shows("Deep"), "everything open");
            show(new MWScreen());
        });
        steps.add(() -> {
            FirstFrames.start();
            show(ConfigScreen.of(spec, null, null));
        });
        steps.add(() -> { });
        steps.add(() -> {
            List<String> changes = FirstFrames.stop();
            changes.forEach(c -> LOG.info("OVERLAYTEST,flicker,{},{}", test, c));
            check(changes.isEmpty(), "opens as it was left from the first frame");
            check(shows("Deep") == on && !shows("Page A"), "sections and tabs as they were left");
            grab("state-" + on);
            find(screen.root(), SearchBar.class).value().set("oth");
        });
        steps.add(() -> { });
        steps.add(() -> show(new MWScreen()));
        steps.add(() -> show(ConfigScreen.of(spec, null, null)));
        steps.add(() -> { });
        steps.add(() -> {
            check(find(screen.root(), SearchBar.class).getText().equals(on ? "oth" : ""), "search as it was left");
            check(shows("Outer") != on, "and its results");
        });
    }

    /** Components of a screen of the mod's own, connected one by one. */
    private static void rememberedParts() {
        var state = new dev.mwtty.mwui.state.ViewState();
        Runnable open = () -> {
            MWScreen s = new MWScreen();
            Stack rows = Stack.vertical();
            for (int i = 0; i < 40; i++) rows.add(new Label("Row " + i));
            var panel = new dev.mwtty.mwui.component.layout.ScrollPanel().add(rows).remember(state, "scroll");
            panel.getConstraints().setWidth(new PixelConstraint(150f));
            panel.getConstraints().setHeight(new PixelConstraint(100f));
            s.root().addChild(panel);
            var side = new dev.mwtty.mwui.component.layout.Sidebar(List.of("One", "Two"), 0).remember(state, "side");
            side.getConstraints().setX(new PixelConstraint(200f));
            side.getConstraints().setWidth(new PixelConstraint(100f));
            s.root().addChild(side);
            show(s);
        };
        steps.add(() -> {
            test = "remember parts";
            LOG.info("OVERLAYTEST,running,{}", test);
            open.run();
        });
        steps.add(() -> {
            sidebar().selected().set(1);
            panel().scrollTo(60f);
        });
        steps.add(() -> { });
        steps.add(() -> show(new MWScreen()));
        steps.add(open);
        steps.add(() -> { });
        steps.add(() -> {
            check(sidebar().selected().get() == 1, "sidebar entry");
            check(near(panel().position(), 60f), "scroll at 60, not " + panel().position());
        });
    }

    /** What a config screen opens on after being closed on its second category, scrolled down. */
    private static void rememberedView(boolean category, boolean scroll) {
        var spec = dev.mwtty.mwui.config.ConfigSpec.create("remember").rememberCategory(category).rememberScroll(scroll);
        for (String name : List.of("First", "Second")) {
            spec.category(name, c -> { for (int i = 0; i < 30; i++) c.toggle(name + i, true).description("Option " + i + " of " + name); });
        }
        steps.add(() -> {
            test = "remember category " + category + ", scroll " + scroll;
            LOG.info("OVERLAYTEST,running,{}", test);
            show(ConfigScreen.of(spec, null, null));
        });
        steps.add(() -> panel().scrollTo(100f));
        steps.add(() -> { });
        steps.add(() -> {
            check(near(panel().position(), 100f), "scrolled the first category");
            sidebar().selected().set(1);
        });
        steps.add(() -> { });
        steps.add(() -> {
            if (scroll) check(near(panel().position(), 0f), "a category not seen yet starts at the top");
            panel().scrollTo(300f);
        });
        steps.add(() -> { });
        steps.add(() -> show(new MWScreen()));
        steps.add(() -> {
            FirstFrames.start();
            show(ConfigScreen.of(spec, null, null));
        });
        steps.add(() -> { });
        steps.add(() -> {
            List<String> changes = FirstFrames.stop();
            changes.forEach(c -> LOG.info("OVERLAYTEST,flicker,{},{}", test, c));
            check(changes.isEmpty(), "opens in place, without a jump");
            check(sidebar().selected().get() == (category ? 1 : 0), "opens on the right category");
            float expected = !scroll ? 0f : category ? 300f : 100f;
            check(near(panel().position(), expected), "opens at " + expected + ", not " + panel().position());
            if (scroll) sidebar().selected().set(category ? 0 : 1);
        });
        steps.add(() -> { });
        steps.add(() -> {
            if (scroll) check(near(panel().position(), category ? 100f : 300f), "the other category keeps its own position");
            find(screen.root(), SearchBar.class).value().set("Option 2");
        });
        steps.add(() -> { });
        steps.add(() -> {
            if (scroll) check(near(panel().position(), 0f), "search results start at the top");
            find(screen.root(), SearchBar.class).value().set("");
        });
        steps.add(() -> { });
        steps.add(() -> {
            if (scroll) check(near(panel().position(), category ? 100f : 300f), "clearing the search goes back");
        });
    }

    private static boolean near(float a, float b) { return Math.abs(a - b) < 0.5f; }

    private static dev.mwtty.mwui.component.layout.ScrollPanel panel() {
        return find(screen.root(), dev.mwtty.mwui.component.layout.ScrollPanel.class);
    }

    private static dev.mwtty.mwui.component.layout.Sidebar sidebar() {
        return find(screen.root(), dev.mwtty.mwui.component.layout.Sidebar.class);
    }

    /** Closed config screens are freed although their options live on, and one that is shown again still follows them. */
    private static void configScreens() {
        MWScreen[] reopened = new MWScreen[1];
        Option<Boolean> enabled = DemoSettings.spec().get("enabled");
        steps.add(() -> {
            test = "config screens";
            LOG.info("OVERLAYTEST,running,{}", test);
            show(reopened[0] = configScreen());
        });
        steps.add(() -> show(new MWScreen()));
        steps.add(() -> {
            System.gc();
            enabled.set(!enabled.get());
            show(reopened[0]);
        });
        steps.add(() -> {
            check(find(screen.root(), Toggle.class).value().get().equals(enabled.get()), "reopened screen follows its options");
            enabled.set(!enabled.get());
            check(find(screen.root(), Toggle.class).value().get().equals(enabled.get()), "and keeps following them");
            reopened[0] = null;
        });

        List<WeakReference<MWScreen>> closed = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            steps.add(() -> {
                show(configScreen());
                closed.add(new WeakReference<>(screen));
            });
        }
        steps.add(() -> show(new MWScreen()));
        steps.add(() -> {
            for (int i = 0; i < 20 && alive(closed) > 0; i++) {
                System.gc();
                try {
                    Thread.sleep(50);
                } catch (InterruptedException e) {
                    throw new IllegalStateException(e);
                }
            }
            LOG.info("OVERLAYTEST,closed config screens still in memory,{} of {}", alive(closed), closed.size());
            check(alive(closed) == 0, "closed config screens are freed");
        });
    }

    private static MWScreen configScreen() { return ConfigScreen.of(DemoSettings.spec(), null, null); }

    private static long alive(List<WeakReference<MWScreen>> screens) {
        return screens.stream().filter(s -> s.get() != null).count();
    }

    private static void show(MWScreen next) {
        screen = next;
        Minecraft.getInstance().setScreenAndShow(next);
    }

    private static void removedWhileOpen(String name, MWComponent control) {
        start(name + " removed while open", control);
        steps.add(() -> press(control));
        steps.add(() -> {
            check(overlays() == 1, "popover shown");
            column.removeChild(group);
        });
        steps.add(() -> {
            check(overlays() == 0, "popover closed with its anchor");
            column.add(group);
        });
        steps.add(() -> press(control));
        steps.add(() -> {
            check(overlays() == 1, "opens again after being put back");
            column.removeChild(group);
        });
        steps.add(() -> check(overlays() == 0, "popover closed again"));
    }

    /** Puts the control in a group below other components, so its position depends on them. */
    private static void start(String name, UIComponent control) {
        steps.add(() -> {
            test = name;
            LOG.info("OVERLAYTEST,running,{}", name);
            group = Stack.vertical().gap(6f).add(new Label(name), control);
            column.add(group);
        });
    }

    private static void press(MWComponent control) {
        control.requestFocus();
        control.keyType('\0', UKeyboard.KEY_ENTER);
    }

    @SuppressWarnings("unchecked")
    private static Dropdown<String> adder(MultiSelect<String> select) {
        return (Dropdown<String>) find(select, Dropdown.class);
    }

    private static TextInput search() { return find(screen.root(), TextInput.class); }

    private static <C> C find(UIComponent c, Class<C> type) {
        if (type.isInstance(c)) return type.cast(c);
        for (UIComponent child : c.getChildren()) {
            C found = find(child, type);
            if (found != null) return found;
        }
        return null;
    }

    private static long overlays() { return screen.root().getChildren().stream().filter(c -> c instanceof OverlayBox).count(); }

    private static boolean shows(String text) { return shows(screen.root(), text); }

    private static boolean shows(UIComponent c, String text) {
        if (c instanceof gg.essential.elementa.components.UIText t && t.getText().equals(text)) return true;
        return c.getChildren().stream().anyMatch(child -> shows(child, text));
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new IllegalStateException("expected: " + what);
    }
}
