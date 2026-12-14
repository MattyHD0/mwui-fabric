package dev.mwtty.mwui.theme;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable set of token values. Only explicitly set tokens are stored, everything else falls back to
 * {@link Token#defaultValue()}. That makes partial overrides trivial: {@code parent.merge(override)}.
 */
public final class Theme {
    private static final Theme EMPTY = new Theme(Map.of());

    private final Map<Token<?>, Object> values;

    private Theme(Map<Token<?>, Object> values) {
        this.values = values;
    }

    /** A theme with no explicit values: every token resolves to its default. */
    public static Theme empty() { return EMPTY; }

    @SuppressWarnings("unchecked")
    public <T> T get(Token<T> token) {
        Object v = values.get(token);
        return v != null ? (T) v : token.defaultValue();
    }

    public boolean has(Token<?> token) { return values.containsKey(token); }

    public <T> Theme with(Token<T> token, T value) {
        Objects.requireNonNull(value, token.id());
        Map<Token<?>, Object> copy = new HashMap<>(values);
        copy.put(token, value);
        return new Theme(Collections.unmodifiableMap(copy));
    }

    /** Values explicitly set on {@code other} win over this theme's values. */
    public Theme merge(Theme other) {
        if (other.values.isEmpty()) return this;
        Map<Token<?>, Object> copy = new HashMap<>(values);
        copy.putAll(other.values);
        return new Theme(Collections.unmodifiableMap(copy));
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Theme t && t.values.equals(values);
    }

    @Override
    public int hashCode() { return values.hashCode(); }
}
