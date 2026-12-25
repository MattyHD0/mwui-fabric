package dev.mwtty.mwui.state;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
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
        prune();
        for (Consumer<? super T> l : new ArrayList<>(listeners)) l.accept(next);
    }

    /**
     * The listener stays (and keeps everything it uses in memory) until the handle is run or this observable is
     * discarded. For components listening to something that outlives them, use {@link #onChange(Object, BiConsumer)}.
     *
     * @return a handle that removes the listener
     */
    public Runnable onChange(Consumer<? super T> listener) {
        prune();
        listeners.add(listener);
        return () -> listeners.remove(listener);
    }

    /**
     * Listens without keeping {@code owner} in memory: the listener goes away with it. For components that listen to
     * a long-lived value, such as an option's. The listener gets the owner as its first argument and must use that
     * one: capturing the owner (also through {@code this} or one of its fields) would keep it alive after all.
     *
     * @return a handle that removes the listener earlier
     */
    public <O> Runnable onChange(O owner, BiConsumer<? super O, ? super T> listener) {
        return onChange(new WeakListener<O, T>(new WeakReference<>(owner), listener));
    }

    private record WeakListener<O, T>(WeakReference<O> owner, BiConsumer<? super O, ? super T> listener) implements Consumer<T> {
        @Override
        public void accept(T value) {
            O o = owner.get();
            if (o != null) listener.accept(o, value);
        }
    }

    /** Drops the listeners whose owner is gone. */
    private void prune() {
        listeners.removeIf(l -> l instanceof WeakListener<?, ?> w && w.owner().get() == null);
    }

    /** Keeps this and {@code other} equal in both directions; this one wins right now. */
    public Runnable link(Observable<T> other) {
        other.set(value);
        Runnable a = onChange(other::set);
        Runnable b = other.onChange(this::set);
        return () -> { a.run(); b.run(); };
    }
}
