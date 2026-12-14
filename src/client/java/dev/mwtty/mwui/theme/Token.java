package dev.mwtty.mwui.theme;

import java.util.Objects;

/**
 * A typed key into a {@link Theme}. Tokens are compared by identity of their id, so mods can define
 * their own (e.g. {@code Token.of("mymod.accent", Color.PINK)}) and store them in the same theme.
 */
public final class Token<T> {
    private final String id;
    private final T defaultValue;

    private Token(String id, T defaultValue) {
        this.id = Objects.requireNonNull(id);
        this.defaultValue = Objects.requireNonNull(defaultValue);
    }

    public static <T> Token<T> of(String id, T defaultValue) {
        return new Token<>(id, defaultValue);
    }

    public String id() { return id; }

    public T defaultValue() { return defaultValue; }

    @Override
    public boolean equals(Object o) {
        return o instanceof Token<?> t && t.id.equals(id);
    }

    @Override
    public int hashCode() { return id.hashCode(); }

    @Override
    public String toString() { return "Token(" + id + ")"; }
}
