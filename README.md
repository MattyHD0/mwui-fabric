# MWUI

A configuration component library for **Fabric** mods (Minecraft **26.3** and **26.2**, **Java 25**) with a modern, web-like look: rounded borders, animated hover and focus, soft shadows, fading overlays and an inheritable theme system. It is built on [Elementa](https://github.com/EssentialGG/Elementa) and includes value binding, JSON persistence and an automatically generated settings screen.

> Client only. Elementa and UniversalCraft are bundled inside the jar (jar-in-jar), so players do not have to install them.

## Contents

1. [Installation](#installation)
   - [Publishing the library](#1-publishing-the-library)
   - [Gradle (Fabric Loom)](#gradle-fabric-loom)
   - [Maven](#maven)
   - [fabric.mod.json](#fabricmodjson)
2. [Your first screen](#your-first-screen)
3. [Components](#components) and [usage examples](#component-examples)
4. [Layout](#layout)
5. [Overlays: tooltips, popovers, modals, toasts](#overlays)
6. [Themes](#themes)
7. [Configuration: generated menus](#configuration-generated-menus)
   - [In code](#in-code) · [With annotations](#with-annotations) · [JSON file](#json-file)
   - [Automatic screen and Mod Menu](#automatic-screen-and-mod-menu)
   - [Custom controls](#custom-controls)
8. [Writing your own components](#writing-your-own-components)
9. [Running the testmod](#running-the-testmod)

---

## Installation

### 1. Publishing the library

For now MWUI is distributed through **Maven local** (the `.m2` folder in your user directory). From the MWUI project:

```powershell
./gradlew publishToMavenLocal
```

This puts `dev.mwtty.mwui:mwui:0.2.2` in `~/.m2/repository/dev/mwtty/mwui/mwui/0.2.2/` (jar, sources and POM). Only projects **on that machine** can see it. To use it on another machine, run the same command there, or copy the jar and add it as a file (`implementation files('libs/mwui-0.2.2.jar')`).

The same sources also build for **Minecraft 26.2**, as `dev.mwtty.mwui:mwui:0.2.2+mc26.2`:

```powershell
./gradlew "-Pmc=26.2" publishToMavenLocal
```

`-Pmc=26.2` works with every task (`build`, `runTestmodClient`...). In the examples below, a 26.2 mod uses these versions instead: MWUI `0.2.2+mc26.2`, Fabric API `0.161.2+26.2`, `universalcraft-26.2-fabric:555` and Mod Menu `20.0.5`.

> The jar already contains Elementa and UniversalCraft. Your code still needs them **at compile time** (the components extend `UIComponent`), which is why they appear as dependencies in the examples below.

### Gradle (Fabric Loom)

Your mod's `build.gradle`:

```groovy
plugins {
    id 'net.fabricmc.fabric-loom' version '1.20.2'
}

repositories {
    mavenLocal()                                                        // dev.mwtty.mwui:mwui
    maven { url = 'https://repo.essential.gg/repository/maven-public' } // Elementa and UniversalCraft
    maven { url = 'https://maven.terraformersmc.com/releases/' }        // Mod Menu (optional)
}

dependencies {
    minecraft "com.mojang:minecraft:26.3"
    implementation "net.fabricmc:fabric-loader:0.20.1"
    implementation "net.fabricmc.fabric-api:fabric-api:0.169.0+26.3"
    implementation "net.fabricmc:fabric-language-kotlin:1.14.4+kotlin.2.5.0"

    // MWUI, packaged inside your jar (jar-in-jar)
    implementation "dev.mwtty.mwui:mwui:0.2.2"
    include "dev.mwtty.mwui:mwui:0.2.2"

    // Needed to compile against the components. They already travel inside MWUI's jar,
    // so compileOnly is enough (do not include them again).
    compileOnly "gg.essential:elementa:787"
    compileOnly "gg.essential:universalcraft-26.3-fabric:555"

    // Optional: the settings button in Mod Menu
    compileOnly "com.terraformersmc:modmenu:21.0.3"
}

java { toolchain { languageVersion = JavaLanguageVersion.of(25) } }
```

Notes:

- If your mod uses **split source sets** (`splitEnvironmentSourceSets()` in Loom), use `clientImplementation` / `clientCompileOnly` instead of `implementation` / `compileOnly` for MWUI, Elementa and UniversalCraft, because MWUI is client only.
- If you prefer **not to bundle** MWUI in your jar and require players to install it as a separate mod, remove the `include` line and declare the dependency in `fabric.mod.json` (see below).
- To test in development with Mod Menu installed: `localRuntime "com.terraformersmc:modmenu:21.0.3"`.

### Maven

Loom, the plugin that builds Fabric mods, only exists for Gradle, so **a Fabric mod is built with Gradle**. MWUI is still a regular Maven artifact: if your project uses Maven (for example an auxiliary module or a tool of your own that uses the components), declare it like this.

`pom.xml`:

```xml
<repositories>
    <!-- mavenLocal is active by default: dev.mwtty.mwui:mwui resolves from ~/.m2 -->
    <repository>
        <id>essential</id>
        <url>https://repo.essential.gg/repository/maven-public</url>
    </repository>
    <repository>
        <id>terraformers</id>
        <url>https://maven.terraformersmc.com/releases/</url>
    </repository>
</repositories>

<dependencies>
    <dependency>
        <groupId>dev.mwtty.mwui</groupId>
        <artifactId>mwui</artifactId>
        <version>0.2.2</version>
    </dependency>

    <!-- To compile against the components (they extend Elementa's UIComponent) -->
    <dependency>
        <groupId>gg.essential</groupId>
        <artifactId>elementa</artifactId>
        <version>787</version>
        <scope>provided</scope>
    </dependency>
    <dependency>
        <groupId>gg.essential</groupId>
        <artifactId>universalcraft-26.3-fabric</artifactId>
        <version>555</version>
        <scope>provided</scope>
    </dependency>
</dependencies>

<properties>
    <maven.compiler.release>25</maven.compiler.release>
</properties>
```

MWUI's POM only declares `fabric-loader`, `fabric-api` and `fabric-language-kotlin` as runtime dependencies; you have to provide Minecraft and the rendering libraries yourself, as above.

### fabric.mod.json

If you bundle MWUI with `include`, you do not need to declare anything. If you require it as a separate mod:

```json
{
  "depends": {
    "fabricloader": ">=0.20.1",
    "minecraft": "~26.3",
    "java": ">=25",
    "mwui": "*"
  }
}
```

And for the Mod Menu button (optional):

```json
{
  "entrypoints": {
    "client": ["com.example.mymod.MyModClient"],
    "modmenu": ["com.example.mymod.MyModMenu"]
  }
}
```

---

## Your first screen

`MWScreen` creates the window and a `ThemeRoot`, closes the topmost overlay first on Esc, enables keyboard focus with Tab and exposes `close()`, which is safe to call from any event.

```java
import dev.mwtty.mwui.component.button.Button;
import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.component.layout.Panel;
import dev.mwtty.mwui.component.layout.Stack;
import dev.mwtty.mwui.component.slider.Slider;
import dev.mwtty.mwui.component.toggle.Toggle;
import dev.mwtty.mwui.screen.MWScreen;
import dev.mwtty.mwui.theme.Themes;
import gg.essential.elementa.constraints.CenterConstraint;
import gg.essential.elementa.constraints.PixelConstraint;

public class MyScreen extends MWScreen {
    public MyScreen() {
        super(Themes.DARK, null);   // theme, parent screen (returned to on close)

        Panel card = new Panel();
        card.shadow(true);
        card.getConstraints().setX(new CenterConstraint());
        card.getConstraints().setY(new CenterConstraint());
        card.getConstraints().setWidth(new PixelConstraint(320f));
        card.getConstraints().setHeight(new PixelConstraint(170f));
        root().addChild(card);

        Toggle sounds = new Toggle(true);
        sounds.value().onChange(on -> System.out.println("sounds = " + on));

        Slider volume = new Slider(0, 1, 0.5, 0.05).showValue();
        volume.getConstraints().setWidth(new PixelConstraint(200f));

        card.add(Stack.vertical().gap(10f).add(
            Label.heading("Settings"),
            Stack.horizontal().gap(8f).add(sounds, new Label("Sounds")),
            volume,
            new Button("Close").onClick(this::close)));
    }
}
```

Opening it (for example from a client command or a key press):

```java
import net.minecraft.client.Minecraft;

Minecraft mc = Minecraft.getInstance();
mc.execute(() -> mc.setScreenAndShow(new MyScreen()));
```

### How values work

Every component that holds a value exposes it as an `Observable<T>`:

```java
Toggle t = new Toggle(false);
t.value().get();                              // read
t.value().set(true);                          // write (notifies listeners)
Runnable unsubscribe = t.value().onChange(v -> {});  // subscribe; call unsubscribe.run() to cancel
t.value().link(otherObservable);              // bind two observables in both directions
```

A listener keeps everything it uses in memory for as long as the observable exists. When a component or screen listens to something that outlives it (an `Option`, a static `Observable`), pass it as the owner, so the listener goes away with it. Use the owner you get as an argument, not `this`:

```java
option.value().onChange(this, (self, v) -> self.update(v));
```

---

## Components

| Group | Components |
|---|---|
| Buttons | `Button` (PRIMARY, SECONDARY, OUTLINE, GHOST, DANGER; SM/MD/LG), `ButtonGroup`, `SegmentedControl` |
| Booleans | `Checkbox` (with indeterminate state), `Toggle`, `RadioGroup` |
| Numeric | `Slider`, `RangeSlider`, `NumberInput` |
| Text | `TextInput` (placeholder, filter, validator, max length, `password`, `icon`, `prefix`, `suffix`), `TextArea`, `SearchBar`, `KeybindInput` |
| Selection | `Dropdown` (searchable), `EnumCycler`, `MultiSelect`, `ListEditor` |
| Color | `ColorPicker`, `ColorSwatch` (opens the picker in a popover) |
| Layout | `Panel`, `Stack`, `Flow`, `Grid`, `ScrollPanel`, `Tabs`, `Collapsible`, `Sidebar`, `Divider` |
| Feedback | `Tooltip`, `Popover`, `Modal`, `Dialog`, `Toast`, `ProgressBar`, `Spinner` |
| Display | `Label`, `Paragraph`, `Badge`, `Chip`, `Icon` (7x7 pixel glyphs) |

All of them support `setDisabled(boolean)` and `.tooltip("text")`.

## Component examples

### Buttons and selection

```java
Button save   = new Button("Save").onClick(() -> System.out.println("saved"));
Button delete = new Button("Delete", Button.Variant.DANGER).size(Button.Size.SM);
Button grey   = new Button("Unavailable", Button.Variant.SECONDARY);
grey.setDisabled(true);

// Segmented control and radio group with any value type
SegmentedControl<String> mode = new SegmentedControl<>(List.of("Easy", "Normal", "Hard"), "Normal");
RadioGroup<Quality> quality = new RadioGroup<>(List.of(Quality.values()), Quality.MEDIUM, Quality::name);

// Dropdown: from an enum, searchable, with a custom label
Dropdown<Biome> biome = Dropdown.ofEnum(Biome.class, Biome.PLAINS).searchable(true);
Dropdown<String> language = new Dropdown<>(List.of("es", "en", "fr"), "en")
    .labeler(code -> code.toUpperCase())
    .placeholder("Language");

// Compact selector: click to advance (left third goes back) or use the arrow keys
EnumCycler<String> level = new EnumCycler<>(List.of("Low", "Medium", "High"), "Medium");

MultiSelect<String> tags = new MultiSelect<>(List.of("PvP", "PvE", "Events"), List.of("PvE"));

// Items that arrive later: Dropdown and MultiSelect accept them at any time, also with the list open
tags.setItems(List.of("PvP", "PvE", "Events", "Trading"));
```

### Numbers and ranges

```java
Slider distance = Slider.ofInt(2, 32, 12).showValue();
Slider opacity  = new Slider(0, 1, 0.8, 0.05);
NumberInput size = NumberInput.ofInt(1, 100, 16);
RangeSlider band = new RangeSlider(0, 100, 20, 60, 1);      // two thumbs
band.value().onChange(r -> System.out.println(r.low() + " .. " + r.high()));

ProgressBar progress = new ProgressBar(0.4f);
progress.setValue(0.75f);
```

### Text

```java
TextInput name = new TextInput("Player name").maxLength(16);
name.setText("Steve");
name.value().onChange(s -> System.out.println(s));          // on every keystroke
name.onCommit(s -> System.out.println("done: " + s));       // Enter or focus lost

// Validation: return an error message, or null when valid (the border turns red)
name.validator(s -> s.isBlank() ? "Cannot be empty" : null);

// Digits only
TextInput port = new TextInput("Port").filter(s -> s.matches("\\d*")).maxLength(5);

// Variants
TextInput password = TextInput.password("Password");
TextInput url      = new TextInput("address").icon(Icon.Glyph.SEARCH).prefix("https://");
TextInput width    = new TextInput("Width").suffix("px");

TextArea notes = new TextArea(4);                            // 4 visible rows; Enter adds a new line
SearchBar search = new SearchBar();
KeybindInput shortcut = new KeybindInput(Keybind.key(UKeyboard.KEY_G, false, false, false));
```

The default width of `TextInput` is 160 px and of `TextArea` 240 px; change it with `getConstraints().setWidth(new PixelConstraint(...))`.

### Color

```java
ColorSwatch tint = new ColorSwatch(new Color(0x3B82F6), true);    // true = with alpha channel
tint.value().onChange(c -> System.out.println(c));
ColorPicker picker = new ColorPicker(new Color(0xEF4444), true);  // inline version
```

### Display

```java
Label title = Label.heading("Title");
Label note  = Label.muted("Secondary text");
Paragraph paragraph = new Paragraph("Text that wraps according to the available width.");
Badge fresh = new Badge("New", Badge.Tone.WARNING);
Chip tag = new Chip("favorite");                             // chip.remove() removes it
Icon ok = new Icon(Icon.Glyph.CHECK, 14f);                   // multiples of 7 stay crisp
Spinner loading = new Spinner();
```

---

## Layout

Positions and sizes use Elementa constraints (`getConstraints().setX(...)`), but most of the time the containers are enough:

```java
// Column and row with spacing
Stack column = Stack.vertical().gap(8f).add(a, b, c);
Stack row    = Stack.horizontal().gap(6f).add(x, y);

// Row that wraps when it does not fit
Flow chips = new Flow().gap(6f, 6f);
chips.add(new Chip("one"), new Chip("two"), new Chip("three"));

// Grid of equal columns
Grid grid = new Grid(3).gap(6f).add(b1, b2, b3, b4, b5);

// Vertical scroll
ScrollPanel list = new ScrollPanel();
list.add(column);

// Thousands of rows: only the visible ones exist as components (put it inside a ScrollPanel)
VirtualList rows = new VirtualList(20f, i -> new Label(names.get(i))).gap(4f);
rows.reset(names.size()); // call it again whenever the items change

// Tabs
Tabs tabs = new Tabs();
tabs.addTab("General", generalPage);
tabs.addTab("Advanced", advancedPage);

// Collapsible section and sidebar
Collapsible advanced = new Collapsible("Advanced options", false);
advanced.content(a, b);
Sidebar categories = new Sidebar(List.of("General", "Video", "Controls"), 0);
categories.selected().onChange(i -> showPage(i));

new Divider();                                                // separator line
```

Rules that avoid layout problems:

- A child with a relative width (`RelativeConstraint`) **inside a parent whose width depends on its children** (`ChildBased…`) causes a `StackOverflowError`, and the game closes with "ElementaRenderer has already been closed". The original error is in `run/logs/latest.log`, not in the crash report. Use fixed widths inside horizontal rows.
- Do not add or remove children during an event or a frame: use `Deferred.later(() -> ...)` (`dev.mwtty.mwui.core.Deferred`).
- Test your screens at GUI scales 1 to 4.

---

## Overlays

Overlays are components that float above the screen. No `ScrollPanel` clips them, they animate when opening and closing (slide and fade), and Esc closes the topmost one first.

```java
// Tooltip: appears next to the cursor after it rests for a moment; disappears when the mouse moves
button.tooltip("Saves the configuration");

// Dialogs
Dialog.confirm(button, "Delete everything?", "This cannot be undone.", "Delete", true,
    () -> System.out.println("confirmed"));
Dialog.alert(button, "Notice", "The file has been saved.");

// Toasts stacked at the bottom right (INFO, SUCCESS, WARNING, DANGER)
Toasts.show(button, "Saved", Toast.Type.SUCCESS);
Toasts.show(button, "Connection lost", Toast.Type.DANGER, 5f);    // 5 seconds

// Your own popover anchored to a component
Popover popover = new Popover().size(220f, 120f);
popover.add(new Label("Content"), new Button("OK").onClick(popover::close));
button.onMouseClickConsumer(e -> popover.show(button));

// Your own modal with a dimmed backdrop
Modal modal = new Modal(280f);
modal.add(Label.heading("Title"), new Label("Message body"));
modal.show(button);
```

`OverlayBox` is the base of all of them: `placement(BELOW | ABOVE | CENTER | MANUAL)`, `scrim(NONE | TRANSPARENT | DIM)`, `slideIn(false)` to turn the animation off, `slideFromBelow(true, 14f)` to make it enter from below, `onShow(...)` and `onClose(...)`.

---

## Themes

A `ThemeRoot` (which `MWScreen` already creates) defines the theme and all its descendants inherit it. There can be several, even nested.

Included themes: `Themes.DARK`, `LIGHT`, `PASTEL_CLOUD`, `PASTEL_BLUSH`, `PASTEL_SMOKE`, `PASTEL_DUSK`, `ONYX` (`Themes.ALL` gathers them by name).

```java
root().setTheme(Themes.LIGHT);                 // hot swap: everything animates to the new theme

// A subtree with different colors
ThemeOverride danger = new ThemeOverride(t -> t
    .with(Tokens.PRIMARY, Colors.rgb(0xEF4444))
    .with(Tokens.RADIUS_MD, 2f));
danger.addChild(new Button("Delete"));
root().addChild(danger);

// A one-off exception on a single component
button.style(t -> t.with(Tokens.PRIMARY, Colors.rgb(0x22C55E)));

// Your own theme based on another
Theme myTheme = Themes.DARK
    .with(Tokens.PRIMARY, Colors.rgb(0x8B5CF6))
    .with(Tokens.RADIUS_MD, 8f)
    .with(Tokens.ANIM_DURATION, 0.15f);            // seconds
```

Available tokens (`dev.mwtty.mwui.theme.Tokens`):

- **Colors:** `BACKGROUND`, `SURFACE`, `SURFACE_VARIANT`, `PRIMARY`, `ON_PRIMARY`, `SECONDARY`, `ACCENT`, `DANGER`, `WARNING`, `SUCCESS`, `TEXT`, `TEXT_MUTED`, `TEXT_DISABLED`, `BORDER`, `BORDER_FOCUS`, `OVERLAY`, `SHADOW`.
- **Shape:** `RADIUS_SM/MD/LG/FULL`, `BORDER_WIDTH`, `FOCUS_RING_WIDTH`.
- **Spacing:** `SPACING_XS/SM/MD/LG/XL`.
- **Sizes:** `CONTROL_HEIGHT_SM/MD/LG`, `FONT_SCALE`.
- **Animation:** `ANIM_DURATION`, `ANIM_STRATEGY`.

Tokens are typed. You can define your own with `Token.of("mymod.something", defaultValue)` and read them with `theme.get(token)`. `Colors` offers `rgb`, `rgba`, `alpha`, `mix`, `lighten` and `darken`.

---

## Configuration: generated menus

You describe the options once and MWUI gives you JSON persistence, validation and a complete screen.

### In code

```java
import dev.mwtty.mwui.config.*;

public final class MyConfig {
    public static final ConfigSpec SPEC = ConfigSpec.create("mymod").version(1);
    public static ConfigManager manager;

    public static void init() {
        SPEC.category("General", c -> {
            Option<Boolean> fancy = c.toggle("fancy", true).description("Fancy graphics");
            c.intSlider("distance", 12, 2, 32).name("Render distance").requiresRestart(true);
            c.text("nickname", "Steve")
                .validator(v -> v.isBlank() ? "Cannot be empty" : null);
            c.color("tint", new Color(0x3B82F6), true);
            c.keybind("open", Keybind.key(UKeyboard.KEY_G, false, false, false));
            c.floatSlider("speed", 1f, 0f, 5f, 0.1f)
                .dependsOn(fancy, on -> on)         // only active while "fancy" is on
                .hideWhenDisabled(true);            // and hidden while it is not
            c.enumOf("quality", Quality.MEDIUM);
            c.stringList("friends", List.of("Alex"));
            c.range("band", new Range(20, 60), 0, 100, 1);
        });

        manager = ConfigManager.forMod(SPEC);       // file config/mymod.json
        manager.load();
        manager.enableAutoSave(500);                // saves 500 ms after the last change
    }

    public static int distance() {
        return SPEC.<Integer>get("distance").get();
    }
}
```

Types available in `ConfigCategory`: `toggle`, `slider`, `floatSlider`, `intSlider`, `number`, `intNumber`, `text`, `dropdown`, `enumOf`, `color`, `keybind`, `stringList`, `range`. Every option supports `name`, `description`, `requiresRestart`, `validator`, `sanitizer`, `dependsOn`, `hideWhenDisabled` and `meta`.

### With annotations

```java
import dev.mwtty.mwui.config.annotations.*;

public class MyConfig {
    @Toggle @Description("Fancy graphics")
    public boolean fancy = true;

    @Slider(min = 2, max = 32) @RequiresRestart
    public int distance = 12;

    @Toggle @DependsOn("fancy")
    public boolean shadows = true;

    @Text(maxLength = 16)
    public String nickname = "Steve";

    @Dropdown
    public Quality quality = Quality.MEDIUM;

    @Category("Controls")
    public Controls controls = new Controls();

    public static class Controls {
        @Keybinding public Keybind open = Keybind.key(UKeyboard.KEY_G, false, false, false);
        @ColorOption public Color tint = new Color(0x3B82F6);
        @RangeOption(min = 0, max = 100) public Range band = new Range(20, 60);
        @ListOption public List<String> friends = List.of("Alex");
    }
}

MyConfig values = new MyConfig();
ConfigSpec spec = ConfigScanner.of("mymod", values);
ConfigManager manager = ConfigManager.forMod(spec);
manager.load();
manager.enableAutoSave(500);
```

> The annotations `@Toggle`, `@Slider` and `@Dropdown` have the same names as the components `Toggle`, `Slider` and `Dropdown`. If you use both in the same file, do not import both packages with `*`: import the classes one by one or write the full name (`@dev.mwtty.mwui.config.annotations.Toggle`). The most convenient approach is to declare the configuration class in its own file.

The initial value of each field is its default. When an option changes, **the field is updated**: read `values.distance` wherever you need it.

Annotations: `@Category`, `@Toggle`, `@Slider`, `@NumberField`, `@Text`, `@Dropdown` (enum or list of strings), `@ColorOption`, `@Keybinding`, `@ListOption`, `@RangeOption`, `@Description`, `@DependsOn`, `@RequiresRestart`. Supported field types: `boolean`, `int`, `float`, `double`, `String`, `enum`, `Color`, `Keybind`, `List<String>`, `Range`.

Settings that annotations cannot express (validators, complex dependencies) are added afterwards on the `spec`:

```java
spec.<String>get("nickname").validator(v -> v.contains(" ") ? "No spaces" : null);
```

### JSON file

```json
{
  "version": 1,
  "options": { "general": { "fancy": true, "distance": 12 } }
}
```

- An invalid value (text where a number goes, an unknown enum constant) keeps the current value and logs a warning.
- A file that is not valid JSON is moved to `<file>.bad` and the defaults are used.
- Writes are atomic (temporary file, then rename).
- If you change ids or meanings, raise `version(n)` and add a migration:

```java
SPEC.version(2).migration(1, json -> {
    // json is the version 1 content; return the version 2 content
    return json;
});
```

### Automatic screen and Mod Menu

```java
Screen screen = ConfigScreen.of(MyConfig.SPEC, MyConfig.manager, parentScreen);
Minecraft.getInstance().setScreenAndShow(screen);
```

It includes a category sidebar, search, one row per option (name, description, restart notice, validation error message, control and Reset button), **Reset all** with confirmation, **Discard** and **Done**.

- Changes apply **live**.
- **Done** and **Esc** save and close; if an option is left with an invalid value, it goes back to its last valid value before saving.
- **Discard** restores the values the screen was opened with and keeps the screen open.
- In narrow windows or at high GUI scales, the control moves below the text and the category column narrows.

**Mod Menu** integration (optional; that class is only loaded if Mod Menu is installed):

```java
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.mwtty.mwui.integration.ModMenuSupport;

public class MyModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return ModMenuSupport.screenFactory(MyConfig.SPEC, MyConfig.manager);
    }
}
```

Register it as the `"modmenu"` entrypoint in your `fabric.mod.json` (see above).

### Custom controls

To teach `ConfigScreen` how to draw an option type MWUI does not know:

```java
ControlRegistry.register(new ControlRegistry.Factory() {
    @Override public boolean supports(Option<?> option) {
        return option.type() == MyType.class;
    }
    @Override @SuppressWarnings("unchecked")
    public MWComponent create(Option<?> option) {
        return new MyTypeEditor((Option<MyType>) option);
    }
});
```

Later registrations take priority over MWUI's own.

Options outlive the screen, so `MyTypeEditor` must listen to its option with `option.value().onChange(this, (self, v) -> ...)`. With the one-argument `onChange`, every screen ever opened would stay in memory.

---

## Writing your own components

Extend `MWComponent` (or `RoundedBox` if you want a rounded border, fill and shadow with hover/focus/pressed states):

```java
public class Counter extends RoundedBox {
    private final Observable<Integer> value = Observable.of(0);
    private final Label label = new Label("0");

    public Counter() {
        setFocusable(true);                          // enables Tab and click-to-focus
        label.getConstraints().setX(new CenterConstraint());
        label.getConstraints().setY(new CenterConstraint());
        content().addChild(label);                   // children go in content(), not in this
        getConstraints().setWidth(new PixelConstraint(60f));
        value.onChange(v -> label.setText(String.valueOf(v)));
    }

    public Observable<Integer> value() { return value; }

    @Override
    protected void clicked() {                       // click, or Enter/Space while focused
        if (!isDisabled()) value.set(value.get() + 1);
    }

    @Override
    protected Color resolveFill(Theme t) {           // colors depend on state and theme
        if (isPressed()) return t.get(Tokens.PRIMARY);
        return isHovering() ? t.get(Tokens.SURFACE_VARIANT) : t.get(Tokens.SURFACE);
    }

    @Override
    protected void restyle(Theme t, boolean animate) {   // the theme or the state changed
        super.restyle(t, animate);
        label.refresh(animate);
        getConstraints().setHeight(new PixelConstraint(t.get(Tokens.CONTROL_HEIGHT_MD)));
    }
}
```

Rules:

- Build the structure in the constructor and apply theme-dependent colors and sizes in `restyle(theme, animate)`. **Do not call `theme()` from the constructor**: there is no tree yet.
- Anything that depends on the measured size of other components (for example the width of a text) is computed in `onFrame()`, which runs once per frame, and the constraint is only reassigned when the value changes.
- Mouse events reach **every** component: check `isPointInside(x, y)` before reacting, and a `dragging` flag during drags.
- Do not change children during an event: use `Deferred.later(...)`.
- To draw your own pixels, override `extractComponent(ElementaExtractor ex)` and use `ex.fill(...)` in physical pixels (convert coordinates with `ex.getGuiScale()`).
- Register the component with `ControlRegistry` if you want it in generated screens.

The full list of lessons learned with Elementa is in [STATUS.md](STATUS.md).

---

## Running the testmod

The project includes a test mod with a gallery of all components:

```powershell
./gradlew build             # compiles and runs the tests
./gradlew runTestmodClient  # test client
```

In game:

- `/mwui` opens the gallery with all the components.
- `/mwui theme` opens the theme demo.
- `/mwui config` opens the generated settings screen. The testmod saves its configuration to `run/config/mwui-test.json`.
- With Mod Menu, the settings button of "MWUI Test" opens the same screen.

---

## License

MWUI is released under the [MIT License](LICENSE).
