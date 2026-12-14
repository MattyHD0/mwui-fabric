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
