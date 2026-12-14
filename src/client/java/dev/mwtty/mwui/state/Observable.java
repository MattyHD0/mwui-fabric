package dev.mwtty.mwui.state;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/** A value holder with change listeners. Every input component exposes its value as one of these. */
public final class Observable<T> {
    private T value;
    private final List<Consumer<? super T>> listeners = new ArrayList<>();

    private Observable(T value) { this.value = value; }

    public static <T> Observable<T> of(T initial) { return new Observable<>(initial); }

    public T get() { return value; }

    /** Sets the value and notifies listeners, unless it is equal to the current one. */
    public void set(T next) {
        if (Objects.equals(value, next)) return;
        value = next;
        for (Consumer<? super T> l : new ArrayList<>(listeners)) l.accept(next);
    }

    /** @return a handle that removes the listener */
    public Runnable onChange(Consumer<? super T> listener) {
        listeners.add(listener);
        return () -> listeners.remove(listener);
    }

    /** Keeps this and {@code other} equal in both directions; this one wins right now. */
    public Runnable link(Observable<T> other) {
        other.set(value);
        Runnable a = onChange(other::set);
        Runnable b = other.onChange(this::set);
        return () -> { a.run(); b.run(); };
    }
}
