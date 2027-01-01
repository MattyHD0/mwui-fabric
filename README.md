# MWUI

[![JitPack](https://jitpack.io/v/MattyHD0/mwui-fabric.svg)](https://jitpack.io/#MattyHD0/mwui-fabric)

A configuration component library for **Fabric** mods (Minecraft **26.3** and **26.2**, **Java 25**) with a modern, web-like look: rounded borders, animated hover and focus, soft shadows, fading overlays and an inheritable theme system. It is built on [Elementa](https://github.com/EssentialGG/Elementa) and includes value binding, JSON persistence and an automatically generated settings screen.

> Client only. Elementa and UniversalCraft are bundled inside the jar (jar-in-jar), so players do not have to install them.

![The same settings card in three themes: Minecraftly with square corners and pixel font, the default Dark theme, and Pastel Bubble with very round corners and a thick round font](docs/images/themes.png)

<p align="center"><em>One screen, three themes: colors, fonts, icons and corner radius all come from the theme.<br><code>MINECRAFTLY</code> · <code>DARK</code> (default) · <code>PASTEL_BUBBLE</code></em></p>

## Gallery

Every component, live, from the [test mod](#running-the-testmod) (`/mwui`). Click a screenshot to see it in full size.

<table>
  <tr>
    <td width="50%" align="center"><a href="docs/images/gallery-controls.png"><img src="docs/images/gallery-controls.png" alt="Gallery tab with buttons, checkboxes, toggles, radio group, sliders, number input, progress bar and spinner"></a><br><sub>Controls</sub></td>
    <td width="50%" align="center"><a href="docs/images/gallery-text-selection.png"><img src="docs/images/gallery-text-selection.png" alt="Gallery tab with text inputs, text area, dropdowns, multi select, search bar, keybinds and list editor"></a><br><sub>Text and selection</sub></td>
  </tr>
  <tr>
    <td width="50%" align="center"><a href="docs/images/gallery-color-display.png"><img src="docs/images/gallery-color-display.png" alt="Gallery tab with color picker, swatches, labels, badges, chips, icons, HUD panel and gauges"></a><br><sub>Color and display</sub></td>
    <td width="50%" align="center"><a href="docs/images/gallery-layout-overlays.png"><img src="docs/images/gallery-layout-overlays.png" alt="Gallery tab with tabs, collapsible, sidebar, scroll panel, grid, flow and buttons that open overlays"></a><br><sub>Layout and overlays</sub></td>
  </tr>
  <tr>
    <td width="50%" align="center"><a href="docs/images/overlays.png"><img src="docs/images/overlays.png" alt="A searchable dropdown open over the gallery, with one toast of each type"></a><br><sub>Open dropdown and toasts</sub></td>
    <td width="50%" align="center"><a href="docs/images/gallery-generated-config.png"><img src="docs/images/gallery-generated-config.png" alt="Gallery tab with the setting rows generated from annotations"></a><br><sub>Settings generated from an annotated class</sub></td>
  </tr>
</table>

### Generated settings screen

[![The same generated settings screen in four themes: Dark, Pastel Bubble, Pastel Cloud and Minecraftly](docs/images/settings.png)](docs/images/settings.png)

You describe the options and MWUI builds the screen, in any theme. Here in `DARK`, `PASTEL_BUBBLE`, `PASTEL_CLOUD` and `MINECRAFTLY`. **[Go to the settings documentation →](#configuration-generated-menus)**

### HUD overlays and editor

![Three overlays in game: coordinates, compass, health and food in the default theme, armor durability in Minecraftly and a quest with a button in Pastel Bubble](docs/images/hud.png)

Three mods, each with its own overlay and theme: status, armor and quest. The code is in the [HUD examples](#hud-examples).

![Moving, resizing, selecting and undoing in the HUD editor](docs/images/hud-editor.gif)

Players arrange each overlay to their liking with the editor. **[Go to the HUD documentation →](#hud-overlays)**

---

## Contents

1. [Installation](#installation)
   - [Gradle (Fabric Loom)](#gradle-fabric-loom)
   - [Maven](#maven)
   - [fabric.mod.json](#fabricmodjson)
   - [Building it yourself](#building-it-yourself)
2. [Your first screen](#your-first-screen)
3. [Components](#components) and [usage examples](#component-examples)
4. [Layout](#layout)
5. [Overlays: tooltips, popovers, modals, toasts](#overlays)
6. [HUD overlays](#hud-overlays)
7. [Themes](#themes)
8. [Configuration: generated menus](#configuration-generated-menus)
   - [In code](#in-code) · [With annotations](#with-annotations) · [JSON file](#json-file)
   - [Automatic screen and Mod Menu](#automatic-screen-and-mod-menu)
   - [Custom controls](#custom-controls)
9. [Writing your own components](#writing-your-own-components)
10. [Running the testmod](#running-the-testmod)

---

## Installation

MWUI is published on [JitPack](https://jitpack.io/#MattyHD0/mwui-fabric), which builds it from the [releases](https://github.com/MattyHD0/mwui-fabric/releases) of this repository. Each release has one artifact per Minecraft version:

| Minecraft | Dependency |
|---|---|
| 26.3 | `com.github.MattyHD0.mwui-fabric:mwui:1.3.2` |
| 26.2 | `com.github.MattyHD0.mwui-fabric:mwui-mc26.2:1.3.2` |

The examples below are for 26.3. A mod for 26.2 uses the other artifact and these versions: Fabric API `0.161.2+26.2`, `universalcraft-26.2-fabric:555` and Mod Menu `20.0.5`.

> The jar already contains Elementa and UniversalCraft. Your code still needs them **at compile time** (the components extend `UIComponent`), which is why they appear as dependencies in the examples below.

### Gradle (Fabric Loom)

Your mod's `build.gradle`:

```groovy
plugins {
    id 'net.fabricmc.fabric-loom' version '1.20.2'
}

repositories {
    maven {                                                             // MWUI
        url = 'https://jitpack.io'
        content { includeGroup 'com.github.MattyHD0.mwui-fabric' }
    }
    maven { url = 'https://repo.essential.gg/repository/maven-public' } // Elementa and UniversalCraft
    maven { url = 'https://maven.terraformersmc.com/releases/' }        // Mod Menu (optional)
}

dependencies {
    minecraft "com.mojang:minecraft:26.3"
    implementation "net.fabricmc:fabric-loader:0.20.1"
    implementation "net.fabricmc.fabric-api:fabric-api:0.169.0+26.3"
    implementation "net.fabricmc:fabric-language-kotlin:1.14.4+kotlin.2.5.0"

    // MWUI, packaged inside your jar (jar-in-jar)
    implementation "com.github.MattyHD0.mwui-fabric:mwui:1.3.2"
    include "com.github.MattyHD0.mwui-fabric:mwui:1.3.2"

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
    <repository>
        <id>jitpack</id>
        <url>https://jitpack.io</url>
    </repository>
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
        <groupId>com.github.MattyHD0.mwui-fabric</groupId>
        <artifactId>mwui</artifactId>
        <version>1.3.2</version>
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

### Building it yourself

To try changes to MWUI in your mod, publish it to **Maven local** (the `.m2` folder in your user directory):

```powershell
./gradlew publishToMavenLocal              # dev.mwtty.mwui:mwui
./gradlew "-Pmc=26.2" publishToMavenLocal  # dev.mwtty.mwui:mwui-mc26.2
```

Then add `mavenLocal()` to the repositories of your mod and use the group `dev.mwtty.mwui`, with the version in `gradle.properties` (`mod_version`). `-Pmc=26.2` works with every task (`build`, `runTestmodClient`...).

---

## Your first screen

`MWScreen` creates the window and a `ThemeRoot`, closes the topmost overlay first on Esc, enables keyboard focus with Tab and exposes `close()`, which is safe to call from any event. It can also be drawn without being open, by calling `extractRenderState` from another screen, like a panel over a container: MWUI frees what it keeps in the GPU once it stops being drawn.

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
| Display | `Label`, `Paragraph`, `Badge`, `Chip`, `Icon` (filled SVG glyphs) |

All of them support `setDisabled(boolean)` and `.tooltip("text")`.

## Component examples

### Buttons and selection

```java
Button save   = new Button("Save").onClick(() -> System.out.println("saved"));
Button delete = new Button("Delete", Button.Variant.DANGER).size(Button.Size.SM);
Button grey   = new Button("Unavailable", Button.Variant.SECONDARY);
Button add    = new Button("Add").icon(Icon.Glyph.PLUS);   // with an empty text, only the icon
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
RangeSlider band = new RangeSlider(0, 100, 20, 60, 1).showValue(); // two thumbs, "20 - 60"
band.showThumbValues();                                     // each number over its thumb
band.formatter(v -> Math.round(v) + "%");                   // how numbers are written, also in Slider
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
Icon ok = new Icon(Icon.Glyph.CHECK, 14f);                   // any size, sharp at every GUI scale
Icon over = new Icon(Icon.Glyph.CHEVRON_UP, 32f).shadow(2.5f); // over the world, like a Label with shadow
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

### Remembering how a screen was left

A `ViewState` that outlives the screen makes it open as the player left it. Each component has its own key:

```java
static final ViewState STATE = new ViewState();     // dev.mwtty.mwui.state

advanced.remember(STATE, "advanced");               // Collapsible: open or closed
tabs.remember(STATE, "tabs");                       // Tabs: the selected one (call it after addTab)
categories.remember(STATE, "category");             // Sidebar
list.remember(STATE, "scroll");                     // ScrollPanel
STATE.track("search", searchBar.value());           // any Observable of a boolean, integer, float or string
```

It lasts until the game closes. To keep it on disk, save `STATE.toJson()` and give it back to `STATE.load(json)` before building the screen, or use `SPEC.viewState()` with `SPEC.rememberState(true)`, which is saved with the [configuration](#automatic-screen-and-mod-menu).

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

## HUD overlays

Each mod can have its own overlay on the game screen. Overlays are independent: each has its own theme, visibility rules, saved layout and editor, and an element that throws is turned off without affecting the rest.

```java
public final class MyModClient implements ClientModInitializer {
    public static final ModHud HUD = ModHud.create("mymod"); // once per mod

    @Override
    public void onInitializeClient() {
        Minecraft mc = Minecraft.getInstance();
        HUD.add("info", HudAnchor.TOP_LEFT, 4, 4, () -> new HudPanel().add(
            new LiveValue("FPS", () -> "" + mc.getFps(), 0.5f),
            new Gauge(() -> mc.player.getHealth() / mc.player.getMaxHealth())
                .color(Tokens.SUCCESS).below(0.3f, Tokens.DANGER)));
        HUD.add("held", HudAnchor.BOTTOM_RIGHT, 4, 4, () -> new ItemView(() -> mc.player.getMainHandItem()));
    }
}
```

The component is passed as a supplier because Minecraft cannot create text yet while mods initialize; it is built when it is first drawn. The two numbers are the distance to the anchor. Pass a `HudPlacement(anchor, x, y, scale)` to give it a default size too.

### HUD examples

The elements of the [screenshot at the top](#hud-overlays-and-editor). `mc` is `Minecraft.getInstance()`.

**Bars that change color** when the value gets low, with text on them:

```java
HUD.add("vitals", HudAnchor.BOTTOM_LEFT, 6, 6, () -> new HudPanel().add(
    new Gauge(() -> mc.player.getHealth() / mc.player.getMaxHealth())
        .color(Tokens.SUCCESS).below(0.6f, Tokens.WARNING).below(0.3f, Tokens.DANGER)
        .label(() -> Math.round(mc.player.getHealth()) + " HP"),
    new Gauge(() -> mc.player.getFoodData().getFoodLevel() / 20.0)
        .color(Tokens.WARNING).label(() -> "Food")));
```

**Items with text beside them**, shown only while the player wears armor:

```java
HUD.add("armor", HudAnchor.RIGHT, 6, 0, () -> {
    HudPanel armor = new HudPanel();
    for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
        armor.add(Stack.horizontal().gap(4f).add(
            new ItemView(() -> mc.player.getItemBySlot(slot)),
            new LiveText(() -> durability(mc.player.getItemBySlot(slot)))));
    }
    return armor;
}).visibleWhen(() -> mc.player.getArmorValue() > 0);

static String durability(ItemStack item) {
    if (!item.isDamageableItem()) return "-";
    return 100 - 100 * item.getDamageValue() / item.getMaxDamage() + "%";
}
```

**A panel with a button** that can be clicked while the chat is open, in another theme:

```java
public static final ModHud HUD = ModHud.create("mymod").theme(Themes.PASTEL_BUBBLE);

HUD.add("quest", HudAnchor.TOP_RIGHT, 6, 6, () -> new HudPanel().gap(5f).padding(8f).opacity(0.9f).add(
    Label.heading("Lumberjack"),
    Label.muted("Collect 10 oak logs"),
    new Gauge(() -> logs / 10.0).width(120f).label(() -> logs + " / 10"),
    new Button("Claim reward").size(Button.Size.SM)
        .onClick(() -> HUD.notify("Come back with 10 logs", Toast.Type.WARNING))
)).interactive(true);

HUD.notify("+1 oak log", Toast.Type.SUCCESS); // from anywhere in the mod
```

**A component of your own** that draws with Minecraft's graphics, here a compass:

```java
class Compass extends MWComponent implements VanillaElement {
    private static final String[] POINTS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"}; // a yaw of 0 is south

    Compass() {
        getConstraints().setWidth(new PixelConstraint(140f));
        getConstraints().setHeight(new PixelConstraint(8f));
    }

    @Override
    public void extractVanilla(GuiGraphicsExtractor graphics) {
        for (int i = 0; i < POINTS.length; i++) {
            float angle = Mth.wrapDegrees(i * 45f - mc.player.getYRot());
            if (Math.abs(angle) > 85f) continue;
            int x = Math.round(getLeft() + getWidth() / 2f + angle * 0.75f - mc.font.width(POINTS[i]) / 2f);
            graphics.text(mc.font, POINTS[i], x, Math.round(getTop()), i % 2 == 0 ? 0xFFFFFFFF : 0xFF9CA3AF);
        }
    }
}

HUD.add("compass", HudAnchor.TOP, 0, 6, () -> new HudPanel().add(new Compass()));
```

### Components

Any MWUI component works, as long as it has a size of its own (not relative to its parent). These are made for the HUD:

| Component | What it does |
|---|---|
| `LiveText(supplier[, seconds])` | Text that follows a value. `.shadow(true)` when it is drawn straight over the world |
| `LiveValue(name, supplier[, seconds])` | Muted name and live value |
| `Gauge(fraction)` | Animated bar: `.color`, `.below(0.3f, Tokens.DANGER)`, `.label(supplier)`, `.width` |
| `ItemView(supplier)` | Item with count and durability: `.size(32)`, `.decorations(false)`. HUD only |
| `HudPanel()` / `HudPanel.row()` | Translucent box that fits its content: `.opacity`, `.padding`, `.gap` |

If a supplier of live text or of a gauge throws, the last value is kept and it is logged once. To draw something else with Minecraft's own graphics, implement `VanillaElement`; it is drawn over the MWUI components.

`HUD.notify("Saved", Toast.Type.SUCCESS)` shows a notification. Those of several mods stack instead of overlapping.

### Visibility

By default an overlay behaves like the vanilla HUD: hidden with F1, and visible behind the chat, the inventory and other screens.

| Method of `ModHud` | Default |
|---|---|
| `create(modId, HudLayer)`: `BEHIND_VANILLA`, `BELOW_CHAT`, `ABOVE_VANILLA` | `BELOW_CHAT` |
| `visibleWhen(condition)` | always |
| `visibleOver(screen -> ...)`: open screens it stays behind | all |
| `visibleWhenGuiHidden(true)`: ignore F1 | `false` |
| `visibleOverDebugScreen(false)`: hide it with F3 | `true` |
| `setEnabled(false)` | enabled |

`HudWidget`, which `add` returns, has its own `visibleWhen`.

### Interactive elements

Elements only display by default. `HUD.add(...).interactive(true)` lets one use the mouse while the chat is open; `HUD.interactiveOver(screen -> ...)` changes on which screens. Clicks on it do not reach the screen underneath. The keyboard always belongs to the open screen, so text fields do not work in a HUD.

### Editor

`HUD.openEditor()`, or `HUD.editor(parent)` for the `Screen`, lets the player arrange the elements of that mod:

- Drag to move, with snapping to edges, centre and other elements (hold Shift to disable it).
- Select several with Ctrl+click, a rectangle dragged from an empty spot, or Ctrl+A. They move, resize (keeping their proportions), hide and reset together.
- Mouse wheel or slider to resize, arrow keys to nudge (Shift: 10 px), Ctrl+Z to undo.
- The ⚙ button in the bottom right corner opens the panel with the size, a switch to hide elements, and buttons to reset one or all. Esc or "Done" goes back.
- "Show hidden elements": turn it off so that the ones already hidden are neither drawn nor picked while you edit.

Changes are saved in `config/<modid>-hud.json`. Element ids are the keys, so keep them between versions. `.movable(false)` fixes an element in place. To add an "Edit HUD" button to the generated settings screen, use `ConfigScreen.of(...).hud(HUD)` or `ModMenuSupport.screenFactory(spec, manager, HUD)`.

## Themes

A `ThemeRoot` (which `MWScreen` already creates) defines the theme and all its descendants inherit it. There can be several, even nested.

Included themes: `Themes.DARK`, `LIGHT`, `PASTEL_CLOUD`, `PASTEL_BLUSH`, `PASTEL_BUBBLE`, `PASTEL_SMOKE`, `PASTEL_DUSK`, `ONYX`, `MINECRAFTLY` (`Themes.ALL` gathers them by name). `MINECRAFTLY` has the font of Minecraft, pixel art icons and square corners, and `PASTEL_BUBBLE` is `PASTEL_BLUSH` with much rounder ones; all but `MINECRAFTLY` have a clean sans serif font, which `PASTEL_BUBBLE` changes for a thick, round one in titles and buttons (see [Fonts](#fonts)).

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
- **Shape:** `RADIUS_SM/MD/LG/FULL`, `BORDER_WIDTH`, `FOCUS_RING_WIDTH`. With the four radii at 0 everything is square, including pills, switches and slider thumbs.
- **Spacing:** `SPACING_XS/SM/MD/LG/XL`.
- **Sizes:** `CONTROL_HEIGHT_SM/MD/LG`.
- **Text:** `FONT` and `FONT_DISPLAY` (titles and buttons), each a `FontFamily` (see below), and `FONT_SCALE`.
- **Icons:** `ICONS`, the `IconSet` that every icon is drawn from (see below).
- **Animation:** `ANIM_DURATION`, `ANIM_STRATEGY`.

Tokens are typed. You can define your own with `Token.of("mymod.something", defaultValue)` and read them with `theme.get(token)`. `Colors` offers `rgb`, `rgba`, `alpha`, `mix`, `lighten` and `darken`.

### Fonts

A theme includes its font: the `FONT` token is a `FontFamily`, a list of font files in order of preference. The first one that exists is used, the next ones supply the characters it lacks, and the font of Minecraft is the last resort.

- `FontFamily.SANS` (default): Segoe UI, which every Windows has and is close to the font of Discord; then Tahoma and Arial, and the equivalents of macOS and Linux.
- `FontFamily.MINECRAFT`: the font of Minecraft, with the changes of the resource packs.
- `FontFamily.BUBBLE`: [Cherry Bomb One](https://github.com/satsuyako/CherryBomb), thick and round. It is included in MWUI, under the SIL Open Font License.

`FONT_DISPLAY` is the font of titles and buttons, for one that would be hard to read in small text. A theme that does not set it uses `FONT` everywhere. In your own screens, `new Label("Title").display()` follows it, and so does `Label.heading`.

```java
Theme classic = Themes.DARK.with(Tokens.FONT, FontFamily.MINECRAFT);
Theme mine    = Themes.DARK.with(Tokens.FONT, FontFamily.of("/assets/mymod/fonts/title.ttf", "verdana.ttf", "arial.ttf"));
```

A name is a file in the font folders of the system; one that starts with `/` is a resource of your mod (`.ttf`, `.otf` or `.ttc`). Every font is scaled so that its capitals are as tall as those of Minecraft, so it fits the same controls. Text is drawn at the exact size in pixels of the screen (that of Minecraft, made of pixels, is rounded to whole ones) and supports the `§` formatting codes.

In your own components `Label` and `Paragraph` follow the theme by themselves. For a plain Elementa text, create a `TextStyle` with it and call `textStyle.apply(theme, 1f)` in `restyle`. To measure text use `theme.get(Tokens.FONT).width(text)`, not `UGraphics.getStringWidth`.

### Icon sets

A theme includes its icons: the `ICONS` token is a folder of SVG files, `IconSet.MODERN` by default. `IconSet.MINECRAFT` (pixel art) is also included. Changing it changes the icons of every control under that theme.

```java
Theme pixels = Themes.DARK.with(Tokens.ICONS, IconSet.MINECRAFT);
Theme mine   = Themes.DARK.with(Tokens.ICONS, new IconSet("/assets/mymod/icons"));
```

The folder has one file per `Icon.Glyph`, in lower case: `check`, `cross`, `plus`, `minus`, `chevron_down`, `chevron_up`, `chevron_left`, `chevron_right`, `search`, `info`, `gear` and `warning` (`.svg`). Missing ones come from `IconSet.MODERN`. The files need a square `viewBox="0 0 N N"` and filled `<path>` elements with absolute `M L H V Q C Z` commands (nonzero fill; no strokes, transforms or other shapes). The colors of the file are ignored: the theme tints them. For pixel art add `shape-rendering="crispEdges"`, which keeps each unit of the viewBox a whole number of pixels (the icon is then drawn up to 1/8 larger, or smaller, than its size). Use the same viewBox for the whole set, so that all its pixels are the same size.

Next to text, a heavy icon stands out more than the words. The controls draw icons 8 to 10 px tall, where the letters are 7 px tall with a 1 px stroke, so give `plus`, `minus` and `cross` a similar stroke. In your own components, `icon.besideText()` lines an icon up with the capitals.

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
            c.section("advanced", "Advanced", "Rarely needed", s -> {   // header that opens and closes
                s.toggle("debug", false);
                s.intSlider("threads", 2, 1, 8);
            });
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

`section(id, name, description, body)` groups options of a category under a header that shows or hides them, closed at first. Inside it you have the same types. It only changes the screen: the options are saved like the rest of the category, the search also finds the ones in closed sections, and whether a section is open is not a setting, so **Reset all** and **Discard** leave it alone. To keep it for the next time, use [`rememberState`](#automatic-screen-and-mod-menu).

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
- Saving keeps the categories and options of the file that the spec does not have, so another version of your mod finds them again.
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

It includes a category sidebar ([screenshot](#generated-settings-screen)), search, one row per option (name, description, restart notice, validation error message, control and Reset button), **Reset all** with confirmation, **Discard** and **Done**.

- Changes apply **live**.
- **Done** and **Esc** save and close; if an option is left with an invalid value, it goes back to its last valid value before saving.
- **Discard** restores the values the screen was opened with and keeps the screen open.
- In narrow windows or at high GUI scales, the control moves below the text and the category column narrows.

It can open as it was left. The settings are independent and off by default:

```java
SPEC.rememberCategory(true)  // opens on the category it was closed on
    .rememberScroll(true)    // each category keeps its scroll position
    .rememberState(true);    // the search, the open sections, and the Collapsible and Tabs inside your custom controls
SPEC.rememberAll(true);      // or the three of them
```

All of it is saved in the JSON file, under `"screen"`, so it survives a restart: call these methods before the first save. If you pass no `ConfigManager`, it lasts until the game closes.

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
./gradlew runOverlayTest    # automatic in-game tests, at 1280x720 and GUI scale 2
./gradlew runHudTest
./gradlew updateScreenshots # retakes the images of this README (docs/images)
```

In game:

- `/mwui` opens the gallery with all the components, grouped in tabs.
- `/mwui theme` opens the theme demo: the same card in three themes side by side, each with a dropdown to change it.
- `/mwui config` opens the generated settings screen. The testmod saves its configuration to `run/config/mwui-test.json`.
- `/mwui hud` shows or hides two demo HUDs, and `/mwui hud edit` opens the editor of the first.
- With Mod Menu, the settings button of "MWUI Test" opens the same screen.

---

## License

MWUI is released under the [MIT License](LICENSE). The included font Cherry Bomb One is under the [SIL Open Font License](src/client/resources/assets/mwui/fonts/cherry_bomb_one_license.txt).
