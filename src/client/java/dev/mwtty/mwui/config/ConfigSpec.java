package dev.mwtty.mwui.config;

import com.google.gson.JsonObject;
import dev.mwtty.mwui.state.ViewState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/**
 * Declares a mod's settings: categories of {@link Option}s. Build it with the fluent API
 * ({@code ConfigSpec.create("mymod").category("General", c -> c.toggle("enabled", true))}) or from an
 * annotated object with {@link ConfigScanner#of}. Persist it with {@link ConfigManager}.
 */
public final class ConfigSpec {
    private final String modId;
    private int version = 1;
    private final Map<String, ConfigCategory> categories = new LinkedHashMap<>();
    private final Map<String, Option<?>> options = new LinkedHashMap<>();
    private final TreeMap<Integer, UnaryOperator<JsonObject>> migrations = new TreeMap<>();

    private boolean rememberCategory, rememberScroll, rememberState;
    private final ViewState viewState = new ViewState();
    // where the settings screen was left; the auto-save thread reads both
    private volatile String lastCategory;
    private final Map<String, Float> scrollPositions = new ConcurrentHashMap<>();

    private ConfigSpec(String modId) { this.modId = modId; }

    public static ConfigSpec create(String modId) { return new ConfigSpec(modId); }

    public String modId() { return modId; }

    public int version() { return version; }

    /** Current format version; bump it when option ids or meaning change and add a {@link #migration}. */
    public ConfigSpec version(int version) { this.version = version; return this; }

    /** The settings screen opens on the category it was closed on. Off by default. */
    public ConfigSpec rememberCategory(boolean remember) { this.rememberCategory = remember; return this; }

    public boolean remembersCategory() { return rememberCategory; }

    /**
     * Each category of the settings screen opens scrolled to where it was left. Off by default, and independent of
     * {@link #rememberCategory}.
     */
    public ConfigSpec rememberScroll(boolean remember) { this.rememberScroll = remember; return this; }

    public boolean remembersScroll() { return rememberScroll; }

    /**
     * The settings screen keeps the rest of its state: the text of the search, which sections
     * ({@link ConfigCategory#section}) are open, and the {@code Collapsible} and {@code Tabs} inside the controls. Off by default, and independent of the other two.
     */
    public ConfigSpec rememberState(boolean remember) { this.rememberState = remember; return this; }

    public boolean remembersState() { return rememberState; }

    /** Turns on (or off) {@link #rememberCategory}, {@link #rememberScroll} and {@link #rememberState} together. */
    public ConfigSpec rememberAll(boolean remember) {
        return rememberCategory(remember).rememberScroll(remember).rememberState(remember);
    }

    /**
     * What {@link #rememberState} remembers. You can connect components of your own screens to it too; it is saved with
     * the config only while {@link #rememberState} is on.
     */
    public ViewState viewState() { return viewState; }

    /** Id of the category the settings screen was closed on; null if it is not known. */
    public String lastCategory() { return lastCategory; }

    public void lastCategory(String id) { this.lastCategory = id; }

    /** Pixels scrolled down in each category of the settings screen, by category id. */
    public Map<String, Float> scrollPositions() { return scrollPositions; }

    /** Adds (or reopens) a category and lets {@code body} fill it. */
    public ConfigSpec category(String name, Consumer<ConfigCategory> body) {
        body.accept(category(name));
        return this;
    }

    public ConfigCategory category(String name) {
        ConfigCategory c = new ConfigCategory(this, name);
        return categories.computeIfAbsent(c.id(), k -> c);
    }

    /** Rewrites the saved options object that was written by {@code fromVersion} so it matches {@code fromVersion + 1}. */
    public ConfigSpec migration(int fromVersion, UnaryOperator<JsonObject> upgrade) {
        migrations.put(fromVersion, upgrade);
        return this;
    }

    public Map<Integer, UnaryOperator<JsonObject>> migrations() { return migrations; }

    public List<ConfigCategory> categories() { return List.copyOf(categories.values()); }

    public List<Option<?>> options() { return List.copyOf(options.values()); }

    @SuppressWarnings("unchecked")
    public <T> Option<T> get(String id) {
        Option<?> o = options.get(id);
        if (o == null) throw new IllegalArgumentException("No option '" + id + "' in " + modId);
        return (Option<T>) o;
    }

    public void resetAll() { new ArrayList<>(options.values()).forEach(Option::reset); }

    void register(Option<?> option) {
        if (options.putIfAbsent(option.id(), option) != null) {
            throw new IllegalArgumentException("Duplicate option id '" + option.id() + "' in " + modId);
        }
    }
}
