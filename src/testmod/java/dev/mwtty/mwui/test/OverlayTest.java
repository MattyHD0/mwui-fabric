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

    /** The panorama behind the screens moves, which changes the pixels. */
    private static void blackBackground() {
        var plain = new gg.essential.elementa.components.UIBlock(Color.BLACK);
        plain.getConstraints().setWidth(new gg.essential.elementa.constraints.RelativeConstraint(1f));
        plain.getConstraints().setHeight(new gg.essential.elementa.constraints.RelativeConstraint(1f));
        screen.root().insertChildAt(plain, 0);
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
        steps.add(() -> {
            grab("theme-demo");
            insideCards(screen.root(), null);
        });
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

    /** No button or chip reaches past the padding of the card it is in. */
    private static void insideCards(UIComponent c, dev.mwtty.mwui.component.layout.Panel card) {
        if (card != null && (c instanceof dev.mwtty.mwui.component.button.Button || c instanceof Chip))
            check(c.getRight() <= card.body().getRight() + 0.5f, c.getClass().getSimpleName() + " inside of its card: " + c.getRight() + " of " + card.body().getRight());
        var inside = c instanceof dev.mwtty.mwui.component.layout.Panel p ? p : card;
        for (UIComponent child : c.getChildren()) insideCards(child, inside);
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

            for (String text : new String[] {"[", "#", "###", "95%", "] ", "\u00a7lbold", ""}) {
                float width = vanilla.getStringWidth(text, 10f), expected = Minecraft.getInstance().font.width(text);
                check(width == expected, "the width of '" + text + "' in the font of Minecraft: " + width + " instead of " + expected);
            }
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

    /** Text is drawn with the size it was given, also when that is not a whole number of pixels, and measured with it. */
    private static void addTextSizeTests() {
        String text = "HHHHHHHHHH";
        float[] sizes = {0.75f, 0.85f, 1f, 1.25f, 1.375f, 2.25f}; // the third is what the others are compared with
        List<Label> labels = new ArrayList<>();
        steps.add(() -> {
            test = "text sizes";
            LOG.info("OVERLAYTEST,running,{}", test);
            showColumn();
            blackBackground();
            for (float size : sizes) {
                Label label = new Label(text).scale(size).color(t -> Color.WHITE);
                labels.add(label);
                column.add(label);
            }
        });
        steps.add(() -> { });
        steps.add(() -> net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().gameRenderer.mainRenderTarget(), image -> {
            try (image) {
                for (Label label : labels) textInk.add(ink(image, label));
            }
        }));
        steps.add(() -> grab("text-sizes"));
        steps.add(() -> {
            check(textInk.size() == sizes.length, "the screenshot was taken");
            float normal = Themes.DARK.get(Tokens.FONT).width(text);
            for (int i = 0; i < sizes.length; i++) {
                float expected = normal * sizes[i];
                LOG.info("OVERLAYTEST,text size,{},measured {} of {},drawn {} of {} pixels", sizes[i], labels.get(i).getWidth(), expected, textInk.get(i), textInk.get(2) * sizes[i]);
                check(Math.abs(labels.get(i).getWidth() - expected) <= 0.6f, "a text of size " + sizes[i] + " is measured with it");
                check(Math.abs(textInk.get(i) - textInk.get(2) * sizes[i]) <= 2, "a text of size " + sizes[i] + " is drawn with it");
            }
        });
    }

    /**
     * Elementa draws the texts in the font of Minecraft into one image, next to each other: none shows a part of another.
     */
    private static void addAtlasTests() {
        List<Label> labels = new ArrayList<>();
        List<Integer> foreign = new ArrayList<>();
        steps.add(() -> {
            test = "texts next to each other";
            LOG.info("OVERLAYTEST,running,{}", test);
            showColumn();
            blackBackground();
            screen.root().setTheme(Themes.DARK.with(Tokens.FONT, dev.mwtty.mwui.font.FontFamily.MINECRAFT));
            // one letter each, so that they are side by side in the image, and those next to each other have other colors
            Stack row = Stack.horizontal().gap(10f);
            for (int i = 0; i < 16; i++) {
                Color color = i % 2 == 0 ? Color.RED : Color.GREEN;
                Label label = new Label("\u00a7lM").scale(2.5f).shadow(true).color(t -> color);
                labels.add(label);
                row.add(label);
            }
            column.add(row);
        });
        steps.add(() -> { });
        steps.add(() -> net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().gameRenderer.mainRenderTarget(), image -> {
            try (image) {
                for (int i = 0; i < labels.size(); i++) foreign.add(pixels(image, labels.get(i), i % 2 == 0 ? 8 : 16));
            }
        }));
        steps.add(() -> grab("texts-next-to-each-other"));
        steps.add(() -> {
            LOG.info("OVERLAYTEST,pixels of another text,{}", foreign);
            check(foreign.size() == labels.size(), "the screenshot was taken");
            check(foreign.stream().allMatch(count -> count == 0), "no text shows pixels of another: " + foreign);
        });
    }

    /** The pixels of a label that are light in the channel at {@code shift}. */
    private static int pixels(com.mojang.blaze3d.platform.NativeImage image, Label label, int shift) {
        int count = 0;
        for (int x = Math.round(label.getLeft() * 2); x < Math.round(label.getRight() * 2) + 8; x++) // the shadow and a bit more
            for (int y = Math.round(label.getTop() * 2); y < Math.round(label.getBottom() * 2); y++)
                if ((image.getPixel(x, y) >> shift & 0xFF) > 0x90) count++;
        return count;
    }

    private static final List<Integer> textInk = new ArrayList<>();

    /** Pixels from the first to the last light column in the row of a label, up to twice its width. */
    private static int ink(com.mojang.blaze3d.platform.NativeImage image, Label label) {
        int first = -1, last = -1, y = Math.round((label.getTop() + label.getHeight() * 0.4f) * 2);
        for (int x = Math.round(label.getLeft() * 2) - 2; x < Math.min(image.getWidth(), (label.getLeft() + label.getWidth() * 2) * 2); x++) {
            if ((image.getPixel(x, y) >> 8 & 0xFF) < 0x90) continue;
            if (first < 0) first = x;
            last = x;
        }
        return last - first + 1;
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
        addTextSizeTests();
        addAtlasTests();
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

        var keybind = new dev.mwtty.mwui.component.input.KeybindInput(dev.mwtty.mwui.state.Keybind.NONE);
        start("keybind takes Tab", keybind);
        steps.add(() -> press(keybind));
        steps.add(() -> keybind.keyType('\0', UKeyboard.KEY_TAB));
        steps.add(() -> {
            var bound = keybind.value().get();
            check(bound.kind() == dev.mwtty.mwui.state.Keybind.Kind.KEY && bound.code() == UKeyboard.KEY_TAB, "Tab is bound");
            check(keybind.isFocused() && !keybind.isListening(), "and the focus stays");
            LOG.info("OVERLAYTEST,keybind,{}", bound.displayName());
            column.removeChild(group);
        });

        for (int code : new int[] {UKeyboard.KEY_LCONTROL, UKeyboard.KEY_RSHIFT, UKeyboard.KEY_LMENU}) keybindTakesModifier(code);

        var combined = new dev.mwtty.mwui.component.input.KeybindInput(dev.mwtty.mwui.state.Keybind.NONE);
        start("keybind waits for the key of a modifier", combined);
        steps.add(() -> press(combined));
        steps.add(() -> {
            screen.keyPressed(key(UKeyboard.KEY_LSHIFT));
            check(combined.isListening(), "Shift alone is not bound until released");
            screen.keyPressed(key(UKeyboard.KEY_K));
            screen.keyReleased(key(UKeyboard.KEY_LSHIFT));
            check(combined.value().get().code() == UKeyboard.KEY_K, "the key is bound, not Shift");
            column.removeChild(group);
        });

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
        manyCategories();
        noCategories();
        focusOutlines();
    }

    /** The focus is a line around controls with a see-through fill: it must not paint what is inside. */
    private static void focusOutlines() {
        var list = new dev.mwtty.mwui.component.layout.Sidebar(List.of("Selected", "Focused", "Other"), 0);
        list.getConstraints().setWidth(new PixelConstraint(120f));
        var segments = new dev.mwtty.mwui.component.toggle.SegmentedControl<>(List.of("One", "Two", "Three"), "One");
        var ghost = new dev.mwtty.mwui.component.button.Button("Ghost", dev.mwtty.mwui.component.button.Button.Variant.GHOST);
        var outline = new dev.mwtty.mwui.component.button.Button("Outline", dev.mwtty.mwui.component.button.Button.Variant.OUTLINE);
        steps.add(() -> {
            test = "focus outlines";
            LOG.info("OVERLAYTEST,running,{}", test);
            showColumn();
            blackBackground();
            column.add(list, segments, ghost, outline);
            HudTest.point(Minecraft.getInstance(), 1f, 1f);
        });
        steps.add(() -> { });
        focusOutline("selected category", () -> (MWComponent) list.getChildren().get(0));
        focusOutline("category", () -> (MWComponent) list.getChildren().get(1));
        focusOutline("segment", () -> focusables(segments).get(1));
        focusOutline("ghost button", () -> ghost);
        focusOutline("outline button", () -> outline);
    }

    private static void focusOutline(String name, java.util.function.Supplier<MWComponent> target) {
        int[] before = new int[2], after = new int[2];
        steps.add(() -> pixels(target.get(), before));
        steps.add(() -> target.get().requestFocus());
        steps.add(() -> { });
        steps.add(() -> {
            grab("focus-" + name);
            pixels(target.get(), after);
        });
        steps.add(() -> { });
        steps.add(() -> {
            LOG.info("OVERLAYTEST,focus,{},inside {} -> {},edge {} -> {}", name, Integer.toHexString(before[0]),
                Integer.toHexString(after[0]), Integer.toHexString(before[1]), Integer.toHexString(after[1]));
            check(before[0] != 0 && before[0] == after[0], "the focus does not paint the inside of the " + name);
            check(before[1] != after[1], "the focus shows around the " + name);
        });
    }

    /** Colour of a pixel inside of {@code c}, away from its text, and of one on its top edge. Known a moment later. */
    private static void pixels(UIComponent c, int[] out) {
        Minecraft mc = Minecraft.getInstance();
        double scale = mc.getWindow().getGuiScale();
        int x = (int) ((c.getLeft() + c.getRight()) / 2f * scale);
        int inside = (int) ((c.getTop() + 2.5f) * scale), edge = (int) ((c.getTop() + 0.5f) * scale);
        net.minecraft.client.Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(), image -> {
            try (image) {
                out[0] = image.getPixel(x, inside);
                out[1] = image.getPixel(x, edge);
            }
        });
    }

    private static List<MWComponent> focusables(UIComponent c) {
        List<MWComponent> out = new ArrayList<>();
        for (UIComponent child : c.getChildren()) {
            if (child instanceof MWComponent m && m.isFocusable()) out.add(m);
            out.addAll(focusables(child));
        }
        return out;
    }

    /** More categories than fit: the list scrolls inside of the card, and the selected or focused one is in view. */
    private static void manyCategories() {
        var spec = categories(9).rememberAll(true);
        spec.categories().getFirst().toggle("restart", true).requiresRestart(true);
        Minecraft mc = Minecraft.getInstance();
        steps.add(() -> {
            test = "many categories";
            LOG.info("OVERLAYTEST,running,{}", test);
            mc.options.guiScale().set(3);
            mc.resizeGui();
            show(ConfigScreen.of(spec, null, null));
        });
        steps.add(() -> { });
        steps.add(() -> {
            grab("categories-top");
            var column = categoryPanel();
            LOG.info("OVERLAYTEST,categories,card bottom {},last entry bottom {}", card().getBottom(), entry(8).getBottom());
            check(column != null || entry(8).getBottom() <= card().getBottom(), "every category inside of the card or in a scroll area");
            check(near(column.getTop(), entry(0).getTop()) && near(column.position(), 0f), "starts at the top");
            check(entry(0).getRight() <= column.getRight() - 7f, "room for the scrollbar");
            UIComponent done = button(screen.root(), "Done");
            float above = done.getTop() - panel().getBottom(), below = card().getBottom() - done.getBottom();
            LOG.info("OVERLAYTEST,footer,{} px above the buttons,{} below", above, below);
            check(Math.abs(above - below) <= 1.5f, "the same space above and below the buttons");
            spec.<Boolean>get("restart").set(false);
            HudTest.point(mc, column.getLeft() + 20f, column.getTop() + 30f);
        });
        steps.add(() -> {
            grab("categories-restart");
            Label note = label(screen.root(), "Some changes need a restart");
            check(note.getTop() >= categoryPanel().getBottom(), "the restart note is below the list");
            for (int i = 0; i < 20; i++) HudTest.scroll(mc, -1d);
        });
        for (int i = 0; i < 3; i++) steps.add(() -> { });
        steps.add(() -> {
            grab("categories-bottom");
            check(inView(8) && !inView(0), "the wheel reaches the last category");
            check(near(panel().position(), 0f), "and does not move the rows");
            HudTest.point(mc, entry(8).getLeft() + 20f, entry(8).getTop() + 10f);
        });
        steps.add(() -> HudTest.button(mc, true));
        steps.add(() -> HudTest.button(mc, false));
        steps.add(() -> { });
        float[] before = new float[1];
        steps.add(() -> {
            check(sidebar().selected().get() == 8 && inView(8), "a click selects it, still in view");
            before[0] = categoryPanel().position();
            check(before[0] > 0f, "without going back to the top");
            HudTest.point(mc, panel().getLeft() + 20f, panel().getTop() + 60f);
        });
        steps.add(() -> { for (int i = 0; i < 3; i++) HudTest.scroll(mc, -1d); });
        for (int i = 0; i < 3; i++) steps.add(() -> { });
        steps.add(() -> {
            check(panel().position() > 10f, "the wheel over the rows moves them");
            check(near(categoryPanel().position(), before[0]), "and not the categories");
            HudTest.point(mc, 1f, 1f);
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
            check(changes.isEmpty(), "opens in place, without a jump");
            check(sidebar().selected().get() == 8 && inView(8), "reopens with the last category in view");
            grab("categories-reopened");
            sidebar().selected().set(0);
        });
        steps.add(() -> { });
        steps.add(() -> { });
        steps.add(() -> {
            check(inView(0) && !inView(8), "selecting from code brings it into view");
            entry(0).requestFocus();
        });
        for (int i = 1; i < 9; i++) {
            int next = i;
            steps.add(() -> entry(next - 1).keyType('\0', UKeyboard.KEY_TAB));
            steps.add(() -> { });
            steps.add(() -> check(entry(next).isFocused() && inView(next), "Tab brings category " + next + " into view"));
        }
        // the bottom entry only half in view: it must not move away from the cursor between press and release
        steps.add(() -> categoryPanel().scrollTo(10f));
        for (int i = 0; i < 3; i++) steps.add(() -> { });
        int[] cut = new int[1];
        steps.add(() -> {
            float bottom = categoryPanel().getBottom();
            for (int i = 0; i < 9; i++) if (entry(i).getTop() < bottom - 2f && entry(i).getBottom() > bottom + 2f) cut[0] = i;
            check(cut[0] > 0, "an entry cut by the edge");
            HudTest.point(mc, entry(cut[0]).getLeft() + 20f, entry(cut[0]).getTop() + 1f);
        });
        steps.add(() -> HudTest.button(mc, true));
        steps.add(() -> HudTest.button(mc, false));
        steps.add(() -> { });
        steps.add(() -> {
            check(sidebar().selected().get() == cut[0], "a click selects an entry cut by the edge");
            check(inView(cut[0]), "and brings it into view");
            sidebar().selected().set(8);
        });
        steps.add(() -> { });
        // the window changes size with the screen open
        steps.add(() -> {
            mc.options.guiScale().set(1);
            mc.resizeGui();
        });
        for (int i = 0; i < 3; i++) steps.add(() -> { });
        steps.add(() -> {
            grab("categories-large");
            for (int i = 0; i < 9; i++) check(inView(i), "category " + i + " in view when all fit");
            check(near(entry(0).getTop(), categoryPanel().getTop()), "back at the top");
            check(near(entry(0).getWidth(), 150f), "full width without a scrollbar");
            mc.options.guiScale().set(3);
            mc.resizeGui();
        });
        for (int i = 0; i < 3; i++) steps.add(() -> { });
        steps.add(() -> {
            check(inView(8), "the selected one stays in view in a smaller window");
            LiveTests.useStandardScreen(mc);
            show(ConfigScreen.of(categories(7), null, null));
        });
        steps.add(() -> { });
        steps.add(() -> {
            grab("categories-seven");
            check(inView(0) && inView(6) && near(entry(0).getWidth(), 150f), "7 fit with GUI scale 2, without a scrollbar");
            check(near(entry(0).getTop() - find(screen.root(), SearchBar.class).getTop(), 28f), "at the same place as always");
        });
    }

    private static void noCategories() {
        steps.add(() -> {
            test = "no categories";
            LOG.info("OVERLAYTEST,running,{}", test);
            show(ConfigScreen.of(categories(0), null, null));
        });
        steps.add(() -> { });
        steps.add(() -> find(screen.root(), SearchBar.class).value().set("text"));
        steps.add(() -> { });
        steps.add(() -> show(new MWScreen()));
    }

    private static dev.mwtty.mwui.config.ConfigSpec categories(int count) {
        var spec = dev.mwtty.mwui.config.ConfigSpec.create("many");
        for (int n = 1; n <= count; n++) {
            String name = "Category " + n;
            spec.category(name, c -> { for (int i = 0; i < 12; i++) c.toggle(c.id() + i, true); });
        }
        return spec;
    }

    private static MWComponent entry(int i) { return (MWComponent) sidebar().getChildren().get(i); }

    private static boolean inView(int i) {
        var column = categoryPanel();
        return entry(i).getTop() >= column.getTop() - 0.5f && entry(i).getBottom() <= column.getBottom() + 0.5f;
    }

    private static UIComponent card() { return find(screen.root(), dev.mwtty.mwui.component.layout.Panel.class); }

    /** The scroll area around the categories, or null. */
    private static dev.mwtty.mwui.component.layout.ScrollPanel categoryPanel() {
        UIComponent c = sidebar();
        while (c != screen.root() && !(c instanceof dev.mwtty.mwui.component.layout.ScrollPanel)) c = c.getParent();
        return c instanceof dev.mwtty.mwui.component.layout.ScrollPanel p ? p : null;
    }

    private static Label label(UIComponent c, String text) {
        if (c instanceof Label l && l.getText().equals(text)) return l;
        for (UIComponent child : c.getChildren()) {
            Label found = label(child, text);
            if (found != null) return found;
        }
        return null;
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
        return rowsPanel(screen.root());
    }

    /** The first scroll area that is not the one of the categories. */
    private static dev.mwtty.mwui.component.layout.ScrollPanel rowsPanel(UIComponent c) {
        if (c instanceof dev.mwtty.mwui.component.layout.ScrollPanel p && find(p, dev.mwtty.mwui.component.layout.Sidebar.class) == null) return p;
        for (UIComponent child : c.getChildren()) {
            var found = rowsPanel(child);
            if (found != null) return found;
        }
        return null;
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

    private static void keybindTakesModifier(int code) {
        var keybind = new dev.mwtty.mwui.component.input.KeybindInput(dev.mwtty.mwui.state.Keybind.NONE);
        start("keybind takes the modifier " + code, keybind);
        steps.add(() -> press(keybind));
        steps.add(() -> {
            screen.keyPressed(key(code));
            screen.keyReleased(key(code));
            var bound = keybind.value().get();
            LOG.info("OVERLAYTEST,keybind,{}", bound.displayName());
            check(bound.code() == code && !bound.ctrl() && !bound.shift() && !bound.alt(), "bound by itself: " + bound);
            check(!keybind.isListening(), "and it stops listening");
            column.removeChild(group);
        });
    }

    private static net.minecraft.client.input.KeyEvent key(int code) { return new net.minecraft.client.input.KeyEvent(code, code, 0); }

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
