package dev.mwtty.mwui.hud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * What the player changed in the HUD editor. Elements they never touched are not in the file, so those follow the
 * mod's defaults; elements in the file that the mod does not have right now are kept.
 */
final class HudLayoutFile {
    private static final Logger LOG = LoggerFactory.getLogger("mwui-hud");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** @param placement null while the element is where the mod put it */
    record Entry(HudPlacement placement, boolean hidden) {
        static final Entry DEFAULT = new Entry(null, false);
    }

    private final Path file;
    private final JsonObject elements;

    HudLayoutFile(Path file) {
        this.file = file;
        elements = read();
    }

    private JsonObject read() {
        if (!Files.exists(file)) return new JsonObject();
        try {
            JsonObject root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            return root.has("elements") ? root.getAsJsonObject("elements") : new JsonObject();
        } catch (IOException | RuntimeException e) {
            LOG.warn("Could not read {}: {}. Using the default HUD layout.", file, e.toString());
            try {
                Files.move(file, file.resolveSibling(file.getFileName() + ".bad"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) {
                // the next save overwrites it
            }
            return new JsonObject();
        }
    }

    Entry get(String id) {
        JsonElement e = elements.get(id);
        if (e == null) return Entry.DEFAULT;
        try {
            JsonObject o = e.getAsJsonObject();
            boolean hidden = o.has("hidden") && o.get("hidden").getAsBoolean();
            if (!o.has("anchor")) return new Entry(null, hidden);
            return new Entry(new HudPlacement(HudAnchor.valueOf(o.get("anchor").getAsString()),
                o.get("x").getAsFloat(), o.get("y").getAsFloat(), o.get("scale").getAsFloat()), hidden);
        } catch (RuntimeException ex) {
            LOG.warn("Ignoring the saved position of '{}' in {}: {}", id, file, ex.toString());
            return Entry.DEFAULT;
        }
    }

    void put(String id, Entry entry) {
        if (entry.equals(Entry.DEFAULT)) {
            elements.remove(id);
            return;
        }
        JsonObject o = new JsonObject();
        HudPlacement p = entry.placement();
        if (p != null) {
            o.addProperty("anchor", p.anchor().name());
            o.addProperty("x", p.x());
            o.addProperty("y", p.y());
            o.addProperty("scale", p.scale());
        }
        if (entry.hidden()) o.addProperty("hidden", true);
        elements.add(id, o);
    }

    void save() {
        JsonObject root = new JsonObject();
        root.addProperty("version", 1);
        root.add("elements", elements);
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(tmp, GSON.toJson(root), StandardCharsets.UTF_8);
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            LOG.error("Could not save {}", file, e);
        }
    }
}
