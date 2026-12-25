package dev.mwtty.mwui.test;

import net.minecraft.client.Minecraft;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.Set;

/**
 * Shared by the in-game tests. They run at 1280x720 (set in build.gradle) with GUI scale 2, and ignore the real mouse
 * and keyboard so that whoever is at the computer cannot disturb them. The window can still be closed to stop a test.
 */
public final class LiveTests {
    public static final boolean RUNNING = Boolean.getBoolean("mwui.hudtest") || Boolean.getBoolean("mwui.overlaytest")
        || Boolean.getBoolean("mwui.showcase");
    /** Keys the test is holding down. */
    public static final Set<Integer> HELD = new HashSet<>();
    private static boolean simulating;

    private LiveTests() {}

    public static boolean blocksInput() { return RUNNING && !simulating; }

    /** Runs input made by the test, which is let through. */
    static void simulate(Runnable input) {
        simulating = true;
        try {
            input.run();
        } finally {
            simulating = false;
        }
    }

    static void useStandardScreen(Minecraft mc) {
        mc.options.guiScale().set(2);
        mc.resizeGui();
        var w = mc.getWindow();
        LoggerFactory.getLogger("mwui-live-test").info("LIVETEST,screen,{}x{},scale {}", w.getWidth(), w.getHeight(), w.getGuiScale());
    }
}
