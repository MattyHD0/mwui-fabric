package dev.mwtty.mwui.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * A named group of options. Add options with the builder methods ({@link #toggle}, {@link #slider}, ...), and group
 * some of them under a header that opens and closes with {@link #section}.
 */
public final class ConfigCategory extends OptionGroup {
    private final ConfigSpec spec;
    private final String id;
    private final String name;
    private final List<ConfigEntry> entries = new ArrayList<>();

    ConfigCategory(ConfigSpec spec, String name) {
        this.spec = spec;
        this.name = name;
        this.id = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
    }

    public String id() { return id; }

    public String name() { return name; }

    /** Every option of the category, also the ones inside its sections. */
    public List<Option<?>> options() {
        List<Option<?>> all = new ArrayList<>();
        for (ConfigEntry e : entries) {
            switch (e) {
                case Option<?> o -> all.add(o);
                case ConfigSection s -> all.addAll(s.options());
            }
        }
        return List.copyOf(all);
    }

    /** What the settings screen shows, in order: options and sections. */
    public List<ConfigEntry> entries() { return List.copyOf(entries); }

    @Override
    public <T> Option<T> add(Option<T> option) {
        spec.register(option);
        entries.add(option);
        return option;
    }

    /**
     * Adds (or reopens) a section: options under a header that shows or hides them, closed at first. It only changes
     * how they are shown: in the file they are saved like the other options of the category, so they can be moved in or
     * out of a section later. Whether it is open is not a setting; {@link ConfigSpec#rememberState} remembers it.
     *
     * @param id unique in the category
     */
    public ConfigSection section(String id, String name, String description, Consumer<ConfigSection> body) {
        ConfigSection section = null;
        for (ConfigEntry e : entries) if (e instanceof ConfigSection s && s.id().equals(id)) section = s;
        if (section == null) entries.add(section = new ConfigSection(spec, id, name, description));
        body.accept(section);
        return section;
    }

    public ConfigSection section(String id, String name, Consumer<ConfigSection> body) { return section(id, name, "", body); }
}
