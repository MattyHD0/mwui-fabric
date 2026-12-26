package dev.mwtty.mwui.config;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import dev.mwtty.mwui.state.Observable;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/**
 * One configurable setting: a typed, observable value with a default, a sanitizer (clamping, rounding),
 * a validator, optional dependencies on other options, and UI hints in {@link #meta()}.
 */
public final class Option<T> implements ConfigEntry {
    private final String id;
    private final Type type;
    private final T defaultValue;
    private final Observable<T> value;
    private final Map<String, Object> meta = new HashMap<>();
    private final List<Dependency<?>> dependencies = new ArrayList<>();
    private final Observable<Boolean> enabled = Observable.of(true);

    private String name;
    private String description = "";
    private boolean requiresRestart;
    private boolean hideWhenDisabled;
    private Function<T, String> validator = v -> null;
    private UnaryOperator<T> sanitizer = v -> v;

    public Option(String id, Type type, T defaultValue) {
        this.id = id;
        this.type = type;
        this.defaultValue = defaultValue;
        this.value = Observable.of(defaultValue);
        this.name = humanize(id);
    }

    private record Dependency<U>(Option<U> on, Predicate<U> test) {
        boolean ok() { return test.test(on.get()); }
    }

    // ---- value ----

    @Override
    public String id() { return id; }

    public Type type() { return type; }

    public T defaultValue() { return defaultValue; }

    public Observable<T> value() { return value; }

    public T get() { return value.get(); }

    /** Sets the value after running it through the sanitizer (so numbers are clamped, for example). */
    public void set(T next) { value.set(sanitizer.apply(next)); }

    public void reset() { set(defaultValue); }

    public boolean isDefault() { return java.util.Objects.equals(value.get(), sanitizer.apply(defaultValue)); }

    /** Error message for the current value, or null when it is valid. */
    public String error() { return validator.apply(value.get()); }

    /** Error message {@code candidate} would get, or null when it is valid (does not change the value). */
    public String validate(T candidate) { return validator.apply(candidate); }

    // ---- configuration (fluent) ----

    @Override
    public String name() { return name; }

    public Option<T> name(String name) { this.name = name; return this; }

    @Override
    public String description() { return description; }

    public Option<T> description(String description) { this.description = description; return this; }

    public boolean requiresRestart() { return requiresRestart; }

    public Option<T> requiresRestart(boolean requiresRestart) { this.requiresRestart = requiresRestart; return this; }

    public Option<T> validator(Function<T, String> validator) { this.validator = validator; return this; }

    /** Applied on every {@link #set} and to the starting value. */
    public Option<T> sanitizer(UnaryOperator<T> sanitizer) {
        this.sanitizer = sanitizer;
        value.set(sanitizer.apply(value.get()));
        return this;
    }

    /** UI hints read by the {@link ControlRegistry} (min, max, step, control, options, ...). */
    public Map<String, Object> meta() { return meta; }

    public Option<T> meta(String key, Object v) { meta.put(key, v); return this; }

    @SuppressWarnings("unchecked")
    public <M> M metaOr(String key, M fallback) {
        Object v = meta.get(key);
        return v == null ? fallback : (M) v;
    }

    // ---- dependencies ----

    /** This option is only enabled while {@code test} holds for {@code other}'s value (all dependencies must hold). */
    public <U> Option<T> dependsOn(Option<U> other, Predicate<U> test) {
        dependencies.add(new Dependency<>(other, test));
        other.value().onChange(v -> recompute());
        recompute();
        return this;
    }

    public Observable<Boolean> enabled() { return enabled; }

    public boolean isEnabled() { return enabled.get(); }

    /** UI hint: hide the row entirely while disabled instead of greying it out. */
    public Option<T> hideWhenDisabled(boolean hide) { this.hideWhenDisabled = hide; return this; }

    public boolean hidesWhenDisabled() { return hideWhenDisabled; }

    private void recompute() { enabled.set(dependencies.stream().allMatch(Dependency::ok)); }

    // ---- JSON ----

    public JsonElement toJson(Gson gson) { return gson.toJsonTree(value.get(), type); }

    /** Reads a value; null or malformed input throws and leaves the option untouched. */
    public void fromJson(Gson gson, JsonElement element) {
        if (element == null || element.isJsonNull()) return;
        T parsed = gson.fromJson(element, type);
        if (parsed != null) set(parsed);
    }

    /** "fastLeaves" / "fast_leaves" -> "Fast Leaves". */
    public static String humanize(String id) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < id.length(); i++) {
            char c = id.charAt(i);
            if (c == '_' || c == '-') { sb.append(' '); continue; }
            if (Character.isUpperCase(c) && i > 0 && Character.isLowerCase(id.charAt(i - 1))) sb.append(' ');
            sb.append(sb.length() == 0 || sb.charAt(sb.length() - 1) == ' ' ? Character.toUpperCase(c) : c);
        }
        return sb.toString();
    }
}
