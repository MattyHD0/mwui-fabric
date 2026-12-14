package dev.mwtty.mwui.config;

import dev.mwtty.mwui.state.Keybind;
import dev.mwtty.mwui.state.Range;

import java.awt.Color;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

/** A named group of options. Add options with the builder methods ({@link #toggle}, {@link #slider}, ...). */
public final class ConfigCategory {
    private final ConfigSpec spec;
    private final String id;
    private final String name;
    private final List<Option<?>> options = new ArrayList<>();

    ConfigCategory(ConfigSpec spec, String name) {
        this.spec = spec;
        this.name = name;
        this.id = name.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
    }

    public String id() { return id; }

    public String name() { return name; }

    public List<Option<?>> options() { return List.copyOf(options); }

    /** Registers an option (ids are unique across the whole spec). */
    public <T> Option<T> add(Option<T> option) {
        spec.register(option);
        options.add(option);
        return option;
    }

    // ---- builders ----

    public Option<Boolean> toggle(String id, boolean def) {
        return add(new Option<>(id, Boolean.class, def)).meta("control", "toggle");
    }

    public Option<Double> slider(String id, double def, double min, double max, double step) {
        return add(new Option<>(id, Double.class, def)).meta("control", "slider").meta("min", min).meta("max", max).meta("step", step)
            .sanitizer(v -> Math.max(min, Math.min(max, v)));
    }

    public Option<Float> floatSlider(String id, float def, float min, float max, float step) {
        return add(new Option<>(id, Float.class, def)).meta("control", "slider").meta("min", (double) min).meta("max", (double) max)
            .meta("step", (double) step).sanitizer(v -> Math.max(min, Math.min(max, v)));
    }

    public Option<Integer> intSlider(String id, int def, int min, int max) {
        return add(new Option<>(id, Integer.class, def)).meta("control", "slider").meta("min", (double) min).meta("max", (double) max)
            .meta("step", 1.0).sanitizer(v -> Math.max(min, Math.min(max, v)));
    }

    /** Like {@link #slider} but edited in a number field. */
    public Option<Double> number(String id, double def, double min, double max, double step) {
        return slider(id, def, min, max, step).meta("control", "number");
    }

    public Option<Integer> intNumber(String id, int def, int min, int max) {
        return intSlider(id, def, min, max).meta("control", "number");
    }

    public Option<String> text(String id, String def) {
        return add(new Option<>(id, String.class, def)).meta("control", "text");
    }

    /** A choice among fixed strings. */
    public Option<String> dropdown(String id, String def, List<String> choices) {
        return add(new Option<>(id, String.class, def)).meta("control", "dropdown").meta("choices", List.copyOf(choices))
            .validator(v -> choices.contains(v) ? null : "Not one of: " + choices);
    }

    public <E extends Enum<E>> Option<E> enumOf(String id, E def) {
        return add(new Option<>(id, def.getDeclaringClass(), def)).meta("control", "enum");
    }

    public Option<Color> color(String id, Color def, boolean withAlpha) {
        return add(new Option<>(id, Color.class, def)).meta("control", "color").meta("alpha", withAlpha);
    }

    public Option<Keybind> keybind(String id, Keybind def) {
        return add(new Option<>(id, Keybind.class, def)).meta("control", "keybind");
    }

    public Option<List<String>> stringList(String id, List<String> def) {
        Type listOfString = new com.google.gson.reflect.TypeToken<List<String>>() {}.getType();
        return add(new Option<>(id, listOfString, List.copyOf(def))).meta("control", "list");
    }

    public Option<Range> range(String id, Range def, double min, double max, double step) {
        return add(new Option<>(id, Range.class, def)).meta("control", "range").meta("min", min).meta("max", max).meta("step", step)
            .sanitizer(r -> new Range(Math.max(min, Math.min(max, r.low())), Math.max(min, Math.min(max, r.high()))));
    }
}
