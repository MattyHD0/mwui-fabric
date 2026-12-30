package dev.mwtty.mwui.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.Color;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.UnaryOperator;

/**
 * Loads and saves a {@link ConfigSpec} as JSON ({@code config/<modid>.json} through {@link #forMod}).
 * Layout: {@code {"version": N, "options": {"<category id>": {"<option id>": value}}}}. Unknown or malformed
 * values keep the option's current value; a file that is not valid JSON is moved aside to {@code .bad}.
 * Saving keeps the categories and options that were loaded and the spec does not have, so that another version
 * of the mod with more of them finds them again.
 * With {@link ConfigSpec#rememberCategory}, {@link ConfigSpec#rememberScroll} or {@link ConfigSpec#rememberState}, a
 * {@code "screen"} object next to {@code "options"} holds where the settings screen was left.
 */
public final class ConfigManager {
    private static final Logger LOG = LoggerFactory.getLogger("mwui-config");
    private static ScheduledExecutorService saver;

    private final ConfigSpec spec;
    private final Path file;
    private final Gson gson = new GsonBuilder().setPrettyPrinting()
        .registerTypeAdapter(Color.class, (com.google.gson.JsonSerializer<Color>) (c, t, ctx) ->
            new com.google.gson.JsonPrimitive(String.format("#%08X", c.getRGB())))
        .registerTypeAdapter(Color.class, (com.google.gson.JsonDeserializer<Color>) (json, t, ctx) ->
            new Color((int) Long.parseLong(json.getAsString().substring(1), 16), true))
        .create();
    private ScheduledFuture<?> pendingSave;
    /** The options of the file as they were loaded, with what this spec does not have. */
    private JsonObject loadedOptions = new JsonObject();

    public ConfigManager(ConfigSpec spec, Path file) {
        this.spec = spec;
        this.file = file;
    }

    /** Stores the config at {@code <fabric config dir>/<modid>.json}. */
    public static ConfigManager forMod(ConfigSpec spec) {
        return new ConfigManager(spec, net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve(spec.modId() + ".json"));
    }

    public Path file() { return file; }

    /** Reads the file if it exists; options missing from it keep their current value. */
    public synchronized void load() {
        if (!Files.exists(file)) return;
        JsonObject root;
        try {
            root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException | JsonParseException | IllegalStateException e) {
            LOG.warn("Could not read {}: {}. Keeping defaults.", file, e.toString());
            quarantine();
            return;
        }
        loadScreen(root.get("screen"));
        int fileVersion = root.has("version") && root.get("version").isJsonPrimitive() ? root.get("version").getAsInt() : spec.version();
        JsonObject options = root.has("options") && root.get("options").isJsonObject() ? root.getAsJsonObject("options") : new JsonObject();
        for (int v = fileVersion; v < spec.version(); v++) {
            UnaryOperator<JsonObject> upgrade = spec.migrations().get(v);
            if (upgrade != null) options = upgrade.apply(options);
        }
        loadedOptions = options;
        for (ConfigCategory cat : spec.categories()) {
            JsonElement c = options.get(cat.id());
            if (c == null || !c.isJsonObject()) continue;
            for (Option<?> o : cat.options()) {
                try {
                    o.fromJson(gson, c.getAsJsonObject().get(o.id()));
                } catch (RuntimeException e) {
                    LOG.warn("Ignoring invalid value for {}.{}: {}", cat.id(), o.id(), e.toString());
                }
            }
        }
    }

    private void loadScreen(JsonElement saved) {
        if (saved == null || !saved.isJsonObject()) return;
        JsonObject screen = saved.getAsJsonObject();
        if (screen.get("category") instanceof JsonPrimitive id) spec.lastCategory(id.getAsString());
        if (screen.get("state") instanceof JsonObject state) spec.viewState().load(state);
        if (!(screen.get("scroll") instanceof JsonObject scroll)) return;
        for (ConfigCategory cat : spec.categories()) {
            if (scroll.get(cat.id()) instanceof JsonPrimitive p && p.isNumber() && Float.isFinite(p.getAsFloat())) {
                spec.scrollPositions().put(cat.id(), p.getAsFloat());
            }
        }
    }

    /** Null if there is nothing to remember. */
    private JsonObject saveScreen() {
        JsonObject screen = new JsonObject();
        String category = spec.lastCategory();
        if (spec.remembersCategory() && category != null) screen.addProperty("category", category);
        if (spec.remembersScroll() && !spec.scrollPositions().isEmpty()) {
            JsonObject scroll = new JsonObject();
            spec.scrollPositions().forEach(scroll::addProperty);
            screen.add("scroll", scroll);
        }
        if (spec.remembersState()) {
            JsonObject state = spec.viewState().toJson();
            if (!state.isEmpty()) screen.add("state", state);
        }
        return screen.isEmpty() ? null : screen;
    }

    private void quarantine() {
        try {
            Files.move(file, file.resolveSibling(file.getFileName() + ".bad"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ignored) {
            // keep going with defaults; the next save overwrites the file
        }
    }

    /** Writes the file atomically (temp file, then move). */
    public synchronized void save() {
        JsonObject options = loadedOptions.deepCopy();
        for (ConfigCategory cat : spec.categories()) {
            JsonObject c = options.get(cat.id()) instanceof JsonObject kept ? kept : new JsonObject();
            for (Option<?> o : cat.options()) c.add(o.id(), o.toJson(gson));
            options.add(cat.id(), c);
        }
        JsonObject root = new JsonObject();
        root.addProperty("version", spec.version());
        root.add("options", options);
        JsonObject screen = saveScreen();
        if (screen != null) root.add("screen", screen);
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(tmp, gson.toJson(root), StandardCharsets.UTF_8);
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            LOG.error("Could not save {}", file, e);
        }
    }

    /** Saves {@code delayMs} after the last change to any option, so dragging a slider writes once. */
    public ConfigManager enableAutoSave(long delayMs) {
        for (Option<?> o : spec.options()) o.value().onChange(v -> schedule(delayMs));
        return this;
    }

    private synchronized void schedule(long delayMs) {
        if (saver == null) {
            saver = Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "mwui-config-saver");
                t.setDaemon(true);
                return t;
            });
        }
        if (pendingSave != null) pendingSave.cancel(false);
        pendingSave = saver.schedule(this::save, delayMs, TimeUnit.MILLISECONDS);
    }

    /** Writes immediately if a debounced save is waiting (call when closing the config screen). */
    public synchronized void flush() {
        if (pendingSave != null && !pendingSave.isDone()) {
            pendingSave.cancel(false);
            save();
        }
    }
}
