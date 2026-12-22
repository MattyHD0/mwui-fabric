package dev.mwtty.mwui.test;

import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/**
 * Opens every {@link StressScreen} in turn and logs a CSV line for each: started by {@code /mwui stress all}, or
 * by itself on joining a world with {@code -Dmwui.bench=true} (the game then closes when it is done).
 */
final class StressBench {
    private static final Logger LOG = LoggerFactory.getLogger("mwui-bench");
    private static final int[] SIZES = {100, 500, 2500};
    private static final double SETTLE = 0.7, PHASE = 1.8, LIMIT = 10; // seconds
    private static final int MIN_FRAMES = 8;

    private static final Deque<Object[]> queue = new ArrayDeque<>();
    private static boolean auto = Boolean.getBoolean("mwui.bench"), quit;
    private static int warmup = 100;
    private static StressScreen screen;
    private static double openMs;
    private static long since;
    private static int from, actedAt, components;
    private static double steadyUi, steadyFrame;

    private StressBench() {}

    static void start() {
        queue.clear();
        queue.add(new Object[] {StressScreen.Kind.EMPTY, 0});
        for (int size : SIZES) {
            for (StressScreen.Kind k : StressScreen.Kind.values()) {
                if (k != StressScreen.Kind.EMPTY) queue.add(new Object[] {k, size});
            }
        }
        LOG.info("BENCH,kind,items,components,build_ms,open_worst_frame_ms,ui_ms_per_frame,frame_ms,action_worst_frame_ms");
    }

    static void tick(Minecraft mc) {
        if (auto && mc.level != null && --warmup <= 0) {
            auto = false;
            quit = true;
            start();
        }
        if (screen == null) {
            if (!queue.isEmpty()) next(mc);
            return;
        }
        if (screen.failed() || mc.gui.screen() != screen) {
            LOG.info("BENCH,{},{},FAILED (screen closed or Elementa error)", screen.kind, screen.count);
            finish(mc);
            return;
        }
        double t = (System.nanoTime() - since) / 1e9;
        int frames = screen.frameMs.size();
        if (actedAt < 0) {
            if (from < 0) {
                if (t > SETTLE && frames >= 3) from = frames;
            } else if (t > SETTLE + PHASE && frames - from >= MIN_FRAMES || t > LIMIT) {
                openMs = worst(screen.frameMs.subList(0, from));
                steadyUi = StressScreen.average(screen.uiMs.subList(from, screen.uiMs.size()));
                steadyFrame = StressScreen.average(screen.frameMs.subList(from, frames));
                components = screen.components();
                actedAt = frames;
                since = System.nanoTime();
                screen.act();
            }
        } else if (t > 1 && frames - actedAt >= 3 || t > LIMIT) {
            LOG.info(String.format(Locale.ROOT, "BENCH,%s,%d,%d,%.1f,%.1f,%.3f,%.2f,%.1f", screen.kind, screen.count,
                components, screen.buildMs, openMs, steadyUi, steadyFrame,
                worst(screen.frameMs.subList(actedAt, frames))));
            finish(mc);
        }
    }

    private static void next(Minecraft mc) {
        Object[] c = queue.poll();
        from = actedAt = -1;
        screen = new StressScreen((StressScreen.Kind) c[0], (int) c[1]);
        since = System.nanoTime();
        mc.setScreenAndShow(screen);
    }

    private static void finish(Minecraft mc) {
        screen = null;
        if (!queue.isEmpty()) return;
        LOG.info("BENCH,done");
        mc.setScreenAndShow(null);
        if (quit) mc.stop();
    }

    private static double worst(List<Double> values) { return values.stream().mapToDouble(d -> d).max().orElse(Double.NaN); }
}
