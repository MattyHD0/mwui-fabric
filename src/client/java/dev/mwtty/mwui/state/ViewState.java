package dev.mwtty.mwui.state;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Remembers how the player left a screen: sections that are open, the selected tab, the text of a search... Keep it
 * somewhere that outlives the screen and connect components to it, each with its own key, for example
 * {@code collapsible.remember(state, "advanced")}. It can be saved with {@link #toJson} and {@link #load}; the one of
 * a config ({@code ConfigSpec.viewState()}) is saved with it.
 */
public final class ViewState {
    // concurrent: the auto-save of a config reads it from another thread
    private final Map<String, JsonPrimitive> values = new ConcurrentHashMap<>();

    /**
     * Gives {@code value} what was saved under {@code key}, if anything, and saves its changes from then on.
     *
     * @return whether there was a saved value of the same type
     */
    @SuppressWarnings("unchecked")
    public <T> boolean track(String key, Observable<T> value) {
        T initial = value.get();
        if (!(initial instanceof Boolean || initial instanceof Integer || initial instanceof Float || initial instanceof String)) {
            throw new IllegalArgumentException("Only booleans, integers, floats and strings can be remembered: " + key);
        }
        Object saved = read(values.get(key), initial);
        if (saved != null) value.set((T) saved);
        value.onChange(v -> put(key, v));
        return saved != null;
    }

    /** Null if nothing was saved, or if it is of another type. */
    private static Object read(JsonPrimitive saved, Object like) {
        if (saved == null) return null;
        if (like instanceof Boolean) return saved.isBoolean() ? saved.getAsBoolean() : null;
        if (like instanceof String) return saved.isString() ? saved.getAsString() : null;
        if (!saved.isNumber()) return null;
        if (like instanceof Integer) return saved.getAsInt();
        return Float.isFinite(saved.getAsFloat()) ? saved.getAsFloat() : null;
    }

    private void put(String key, Object value) {
        if (value instanceof Boolean b) values.put(key, new JsonPrimitive(b));
        else if (value instanceof Number n) values.put(key, new JsonPrimitive(n));
        else if (value != null) values.put(key, new JsonPrimitive(value.toString()));
    }

    /** Forgets everything; components already connected keep what they show. */
    public void clear() { values.clear(); }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        values.forEach(json::add);
        return json;
    }

    /** Replaces what is remembered. Call it before connecting the components. Values of other kinds are ignored. */
    public void load(JsonObject json) {
        values.clear();
        for (Map.Entry<String, JsonElement> e : json.entrySet()) {
            if (e.getValue() instanceof JsonPrimitive p) values.put(e.getKey(), p);
        }
    }
}
