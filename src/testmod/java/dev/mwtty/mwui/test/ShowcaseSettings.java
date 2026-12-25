package dev.mwtty.mwui.test;

import dev.mwtty.mwui.config.ConfigSpec;
import dev.mwtty.mwui.config.Option;
import dev.mwtty.mwui.state.Keybind;
import dev.mwtty.mwui.state.Range;
import gg.essential.universal.UKeyboard;

import java.awt.Color;
import java.util.List;

/** The settings of a made-up minimap, for the screenshots of the generated screen in the README. Nothing is saved. */
final class ShowcaseSettings {
    enum Shape { ROUND, SQUARE }

    private ShowcaseSettings() {}

    static ConfigSpec create() {
        ConfigSpec spec = ConfigSpec.create("minimap");
        spec.category("Map", c -> {
            Option<Boolean> show = c.toggle("show", true).name("Show minimap").description("Also with a key, in Controls");
            c.intSlider("size", 120, 60, 240).description("Width in pixels").dependsOn(show, on -> on);
            c.enumOf("shape", Shape.ROUND);
            c.intSlider("distance", 12, 2, 32).name("Map distance").description("In chunks").requiresRestart(true);
            c.color("border", new Color(0x3B82F6), true).name("Border color");
        });
        spec.category("Waypoints", c -> {
            c.toggle("beams", true).name("Light beams").description("Visible from far away");
            c.text("home", "Home").name("Home name").description("Shown on the map")
                .validator(v -> v.isBlank() ? "Cannot be empty" : null);
            c.range("fade", new Range(20, 60), 0, 100, 1).name("Fade distance").description("Where waypoints start and end fading");
            c.stringList("hidden", List.of("Nether portal", "Old base")).name("Hidden waypoints");
        });
        spec.category("Controls", c -> {
            c.keybind("open", Keybind.key(UKeyboard.KEY_M, false, false, false)).name("Open the map");
            c.keybind("toggle", Keybind.key(UKeyboard.KEY_N, false, false, false)).name("Show or hide the minimap");
            c.keybind("waypoint", Keybind.key(UKeyboard.KEY_B, false, false, false)).name("New waypoint");
            c.floatSlider("zoom", 1f, 0.5f, 4f, 0.1f).name("Zoom speed");
        });
        return spec;
    }
}
