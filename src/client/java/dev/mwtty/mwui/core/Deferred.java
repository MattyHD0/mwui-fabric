package dev.mwtty.mwui.core;

import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Runs code at the end of the client tick, outside Elementa's draw and event loops. Removing components
 * while Elementa iterates over their parent's children is unsafe, so overlays detach through here.
 */
public final class Deferred {
    private static final ConcurrentLinkedQueue<Runnable> QUEUE = new ConcurrentLinkedQueue<>();

    private Deferred() {}

    public static void later(Runnable task) { QUEUE.add(task); }

    /** Called by the library's client tick hook. */
    public static void drain() {
        Runnable task;
        while ((task = QUEUE.poll()) != null) {
            try {
                task.run();
            } catch (RuntimeException e) {
                // A failed cleanup must not take the game down with it.
                e.printStackTrace();
            }
        }
    }
}
