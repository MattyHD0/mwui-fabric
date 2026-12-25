package dev.mwtty.mwui.component.hud;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * A value read from the game every frame. If the supplier throws (typically because there is no player yet) it keeps
 * the previous value instead of breaking the HUD, and logs it once.
 */
final class Live<T> {
    private static final Logger LOG = LoggerFactory.getLogger("mwui-hud");

    private final Supplier<? extends T> supplier;
    private final long interval;
    private T value;
    private long next = Long.MIN_VALUE;
    private boolean reported;

    Live(Supplier<? extends T> supplier, T initial, float seconds) {
        this.supplier = Objects.requireNonNull(supplier);
        value = initial;
        interval = (long) (seconds * 1e9);
    }

    T get() { return value; }

    /** @return whether the value changed */
    boolean poll() {
        long now = System.nanoTime();
        if (next != Long.MIN_VALUE && now - next < 0) return false;
        next = now + interval;
        try {
            T read = supplier.get();
            if (read == null || read.equals(value)) return false;
            value = read;
            return true;
        } catch (RuntimeException e) {
            if (!reported) LOG.warn("A HUD value could not be read; keeping the last one", e);
            reported = true;
            return false;
        }
    }
}
