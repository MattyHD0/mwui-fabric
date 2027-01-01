package dev.mwtty.mwui.core;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Remembers when each thing was last used, and gives back the ones that have not been used for a while. */
final class IdleTracker<T> {
    private final long idleMillis;
    private final Map<T, Long> lastUse = new HashMap<>();

    IdleTracker(long idleMillis) { this.idleMillis = idleMillis; }

    void used(T thing, long now) { lastUse.put(thing, now); }

    /**
     * Forgets the things that are idle at {@code now} and passes each one to {@code release}. Those that {@code keep}
     * accepts are forgotten without being released.
     */
    void sweep(long now, Predicate<T> keep, Consumer<T> release) {
        for (Iterator<Map.Entry<T, Long>> entries = lastUse.entrySet().iterator(); entries.hasNext(); ) {
            Map.Entry<T, Long> entry = entries.next();
            T thing = entry.getKey();
            boolean kept = keep.test(thing);
            if (!kept && now - entry.getValue() < idleMillis) continue;
            entries.remove();
            if (!kept) release.accept(thing);
        }
    }
}
