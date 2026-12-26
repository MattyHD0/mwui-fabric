package dev.mwtty.mwui.config;

import java.util.ArrayList;
import java.util.List;

/** Options of a category under a header that shows or hides them. Made with {@link ConfigCategory#section}. */
public final class ConfigSection extends OptionGroup implements ConfigEntry {
    private final ConfigSpec spec;
    private final String id, name, description;
    private final List<Option<?>> options = new ArrayList<>();

    ConfigSection(ConfigSpec spec, String id, String name, String description) {
        this.spec = spec;
        this.id = id;
        this.name = name;
        this.description = description;
    }

    @Override
    public String id() { return id; }

    @Override
    public String name() { return name; }

    @Override
    public String description() { return description; }

    public List<Option<?>> options() { return List.copyOf(options); }

    @Override
    public <T> Option<T> add(Option<T> option) {
        spec.register(option);
        options.add(option);
        return option;
    }
}
