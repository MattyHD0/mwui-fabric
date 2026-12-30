package dev.mwtty.mwui.config;

import dev.mwtty.mwui.config.annotations.*;
import dev.mwtty.mwui.state.Keybind;
import dev.mwtty.mwui.state.Range;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.Color;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConfigTest {
    enum Quality { LOW, HIGH }

    @Category("Video")
    static class Video {
        @Slider(min = 10, max = 100) @Description(name = "Field of view", value = "How wide you see") int fov = 70;
        @Dropdown Quality quality = Quality.HIGH;
        @ColorOption Color tint = new Color(0xCC3B82F6, true);
    }

    static class Settings {
        @Toggle boolean enabled = true;
        @Toggle @DependsOn("enabled") @RequiresRestart boolean extra = false;
        @Text(maxLength = 8) String name = "Steve";
        @Keybinding Keybind open = Keybind.key(75, true, false, false);
        @ListOption List<String> friends = List.of("a", "b");
        @RangeOption(min = 0, max = 10) Range band = new Range(2, 8);
        Video video = new Video();
        @Category("Audio") Audio audio = new Audio();
    }

    @Category("Audio")
    static class Audio {
        @NumberField(min = 0, max = 1, step = 0.1) double volume = 0.5;
    }

    @Test
    void optionClampsAndResets() {
        ConfigSpec spec = ConfigSpec.create("t");
        spec.category("A", c -> c.intSlider("n", 5, 0, 10));
        Option<Integer> n = spec.get("n");
        n.set(99);
        assertEquals(10, n.get());
        n.set(-4);
        assertEquals(0, n.get());
        assertFalse(n.isDefault());
        n.reset();
        assertEquals(5, n.get());
        assertTrue(n.isDefault());
    }

    @Test
    void dropdownValidates() {
        ConfigSpec spec = ConfigSpec.create("t");
        spec.category("A", c -> c.dropdown("mode", "x", List.of("x", "y")));
        Option<String> mode = spec.get("mode");
        assertNull(mode.error());
        mode.set("z");
        assertNotNull(mode.error());
    }

    @Test
    void dependenciesToggleEnabled() {
        ConfigSpec spec = ConfigSpec.create("t");
        spec.category("A", c -> {
            Option<Boolean> on = c.toggle("on", false);
            c.toggle("child", false).dependsOn(on, v -> v);
        });
        Option<Boolean> on = spec.get("on"), child = spec.get("child");
        assertFalse(child.isEnabled());
        on.set(true);
        assertTrue(child.isEnabled());
    }

    @Test
    void duplicateIdsRejected() {
        ConfigSpec spec = ConfigSpec.create("t");
        spec.category("A", c -> c.toggle("x", true));
        assertThrows(IllegalArgumentException.class, () -> spec.category("B", c -> c.toggle("x", false)));
    }

    @Test
    void humanizesNames() {
        assertEquals("Fast Leaves", Option.humanize("fastLeaves"));
        assertEquals("Max Speed", Option.humanize("max_speed"));
    }

    @Test
    void scannerBindsFieldsBothWays() {
        Settings s = new Settings();
        ConfigSpec spec = ConfigScanner.of("t", s);
        assertEquals(List.of("general", "video", "audio"), spec.categories().stream().map(ConfigCategory::id).toList());
        Option<Integer> fov = spec.get("fov");
        assertEquals("Field of view", fov.name());
        fov.set(500);
        assertEquals(100, s.video.fov);
        Option<Boolean> extra = spec.get("extra");
        assertTrue(extra.isEnabled()); // "enabled" starts true
        assertTrue(extra.requiresRestart());
        Option<Boolean> enabled = spec.get("enabled");
        enabled.set(false);
        assertFalse(extra.isEnabled());
        enabled.set(true);
        assertTrue(extra.isEnabled());
        Option<Quality> quality = spec.get("quality");
        quality.set(Quality.LOW);
        assertEquals(Quality.LOW, s.video.quality);
    }

    @Test
    void roundTripThroughJson(@TempDir Path dir) throws Exception {
        Settings a = new Settings();
        ConfigSpec specA = ConfigScanner.of("t", a);
        specA.<String>get("name").set("Alex");
        specA.<Integer>get("fov").set(90);
        specA.<Quality>get("quality").set(Quality.LOW);
        specA.<Color>get("tint").set(new Color(0x80FF0000, true));
        specA.<Keybind>get("open").set(Keybind.mouse(2, false, true, false));
        specA.<List<String>>get("friends").set(List.of("x", "y", "z"));
        specA.<Range>get("band").set(new Range(1, 4));
        specA.<Double>get("volume").set(0.8);
        ConfigManager mgrA = new ConfigManager(specA, dir.resolve("t.json"));
        mgrA.save();
        assertTrue(Files.exists(dir.resolve("t.json")));

        Settings b = new Settings();
        ConfigSpec specB = ConfigScanner.of("t", b);
        new ConfigManager(specB, dir.resolve("t.json")).load();
        assertEquals("Alex", b.name);
        assertEquals(90, b.video.fov);
        assertEquals(Quality.LOW, b.video.quality);
        assertEquals(new Color(0x80FF0000, true), b.video.tint);
        assertEquals(Keybind.mouse(2, false, true, false), b.open);
        assertEquals(List.of("x", "y", "z"), b.friends);
        assertEquals(new Range(1, 4), b.band);
        assertEquals(0.8, b.audio.volume);
    }

    @Test
    void savingKeepsWhatTheSpecDoesNotHave(@TempDir Path dir) {
        Path file = dir.resolve("t.json");
        ConfigSpec full = ConfigSpec.create("t").category("Shared", c -> {
            c.toggle("shown", false);
            c.intSlider("extra", 5, 0, 10);
        }).category("Only Here", c -> c.toggle("on", false));
        full.<Integer>get("extra").set(8);
        full.<Boolean>get("on").set(true);
        new ConfigManager(full, file).save();

        ConfigSpec fewer = ConfigSpec.create("t").category("Shared", c -> c.toggle("shown", false));
        ConfigManager manager = new ConfigManager(fewer, file);
        manager.load();
        fewer.<Boolean>get("shown").set(true);
        manager.save();

        full.resetAll();
        new ConfigManager(full, file).load();
        assertTrue(full.<Boolean>get("shown").get());
        assertEquals(8, full.<Integer>get("extra").get());
        assertTrue(full.<Boolean>get("on").get());
    }

    @Test
    void badValuesKeepDefaultsAndCorruptFileIsMovedAside(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("t.json");
        Files.writeString(f, "{\"version\":1,\"options\":{\"video\":{\"fov\":\"banana\",\"quality\":\"NOPE\"},\"general\":{\"name\":\"Bo\"}}}");
        Settings s = new Settings();
        new ConfigManager(ConfigScanner.of("t", s), f).load();
        assertEquals(70, s.video.fov);
        assertEquals(Quality.HIGH, s.video.quality);
        assertEquals("Bo", s.name);

        Files.writeString(f, "not json {{{");
        Settings s2 = new Settings();
        new ConfigManager(ConfigScanner.of("t", s2), f).load();
        assertEquals(70, s2.video.fov);
        assertTrue(Files.exists(dir.resolve("t.json.bad")));
    }

    private static ConfigSpec twoCategories() {
        return ConfigSpec.create("t").category("One", c -> c.toggle("a", true)).category("Two", c -> c.toggle("b", true));
    }

    @Test
    void remembersCategoryAndScrollSeparately(@TempDir Path dir) {
        for (boolean category : new boolean[] {false, true}) {
            for (boolean scroll : new boolean[] {false, true}) {
                Path f = dir.resolve(category + "-" + scroll + ".json");
                ConfigSpec spec = twoCategories().rememberCategory(category).rememberScroll(scroll);
                spec.lastCategory("two");
                spec.scrollPositions().put("two", 42.5f);
                new ConfigManager(spec, f).save();

                ConfigSpec loaded = twoCategories();
                new ConfigManager(loaded, f).load();
                assertEquals(category ? "two" : null, loaded.lastCategory());
                assertEquals(scroll ? java.util.Map.of("two", 42.5f) : java.util.Map.of(), loaded.scrollPositions());
            }
        }
    }

    @Test
    void remembersViewState(@TempDir Path dir) {
        for (boolean on : new boolean[] {false, true}) {
            Path f = dir.resolve(on + ".json");
            ConfigSpec spec = twoCategories().rememberState(on);
            var open = dev.mwtty.mwui.state.Observable.of(false);
            var tab = dev.mwtty.mwui.state.Observable.of(0);
            var text = dev.mwtty.mwui.state.Observable.of("");
            assertFalse(spec.viewState().track("open", open));
            spec.viewState().track("tab", tab);
            spec.viewState().track("text", text);
            open.set(true);
            tab.set(2);
            text.set("fov");
            new ConfigManager(spec, f).save();

            ConfigSpec loaded = twoCategories();
            new ConfigManager(loaded, f).load();
            var open2 = dev.mwtty.mwui.state.Observable.of(false);
            var tab2 = dev.mwtty.mwui.state.Observable.of(0);
            var text2 = dev.mwtty.mwui.state.Observable.of("");
            assertEquals(on, loaded.viewState().track("open", open2));
            loaded.viewState().track("tab", tab2);
            loaded.viewState().track("text", text2);
            assertEquals(on, open2.get());
            assertEquals(on ? 2 : 0, tab2.get());
            assertEquals(on ? "fov" : "", text2.get());
            // a key that now holds another type starts from its default
            var other = dev.mwtty.mwui.state.Observable.of(7);
            assertFalse(loaded.viewState().track("text", other));
            assertEquals(7, other.get());
        }
    }

    @Test
    void badScreenStateIsIgnored(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("t.json");
        Files.writeString(f, "{\"version\":1,\"screen\":{\"category\":[],\"scroll\":{\"one\":\"x\",\"gone\":5}},\"options\":{\"one\":{\"a\":false}}}");
        ConfigSpec spec = twoCategories();
        new ConfigManager(spec, f).load();
        assertNull(spec.lastCategory());
        assertTrue(spec.scrollPositions().isEmpty());
        assertEquals(false, spec.get("a").get());
    }

    @Test
    void sectionsOnlyChangeHowOptionsAreShown(@TempDir Path dir) throws Exception {
        ConfigSpec spec = ConfigSpec.create("t").rememberState(true);
        spec.category("A", c -> {
            c.toggle("first", true);
            c.section("more", "More", "Details", s -> s.intSlider("inside", 5, 0, 10));
            c.toggle("last", true);
            c.section("more", "More", s -> s.toggle("late", false));
        });
        ConfigCategory a = spec.category("A");
        assertEquals(List.of("first", "more", "last"), a.entries().stream().map(ConfigEntry::id).toList());
        assertEquals(List.of("first", "inside", "late", "last"), a.options().stream().map(Option::id).toList());
        assertThrows(IllegalArgumentException.class, () -> a.section("other", "Other", s -> s.toggle("first", true)));

        spec.<Integer>get("inside").set(8);
        var open = dev.mwtty.mwui.state.Observable.of(false);
        spec.viewState().track("section/a/more", open);
        open.set(true);
        Path f = dir.resolve("t.json");
        new ConfigManager(spec, f).save();
        spec.resetAll();
        assertEquals(5, spec.get("inside").get());
        assertTrue(open.get());

        // the same file, read by a config without the section
        ConfigSpec flat = ConfigSpec.create("t");
        flat.category("A", c -> c.intSlider("inside", 5, 0, 10));
        new ConfigManager(flat, f).load();
        assertEquals(8, flat.get("inside").get());
    }

    @Test
    void migrationsRunInOrder(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("t.json");
        Files.writeString(f, "{\"version\":1,\"options\":{\"general\":{\"oldName\":\"Zed\"}}}");
        ConfigSpec spec = ConfigSpec.create("t").version(2).migration(1, opts -> {
            var general = opts.getAsJsonObject("general");
            general.add("name", general.remove("oldName"));
            return opts;
        });
        spec.category("General", c -> c.text("name", "Steve"));
        new ConfigManager(spec, f).load();
        assertEquals("Zed", spec.<String>get("name").get());
    }
}
