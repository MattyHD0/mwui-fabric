package dev.mwtty.mwui.test;

import dev.mwtty.mwui.component.feedback.Toast;
import dev.mwtty.mwui.component.feedback.Toasts;
import gg.essential.universal.UKeyboard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Takes the screenshots of the README: {@code ./gradlew updateScreenshots} opens a client at 1600x900 and GUI scale 2,
 * saves each screen and closes.
 */
final class Showcase {
    private static final Logger LOG = LoggerFactory.getLogger("mwui-showcase");
    /** Enough for the animations to end. */
    private static final int TICKS_PER_STEP = 15;

    private static final Deque<Runnable> steps = new ArrayDeque<>();
    private static boolean pending = Boolean.getBoolean("mwui.showcase"), started;
    private static int wait = 40;
    private static GalleryScreen gallery;

    private Showcase() {}

    static void tick(Minecraft mc) {
        if (!pending || mc.gui.overlay() != null || --wait > 0) return;
        wait = TICKS_PER_STEP;
        try {
            if (!started) {
                started = true;
                LiveTests.useStandardScreen(mc);
                addSteps(mc);
                return;
            }
            Runnable step = steps.poll();
            if (step != null) {
                step.run();
                return;
            }
            LOG.info("SHOWCASE,DONE");
        } catch (RuntimeException e) {
            LOG.error("SHOWCASE,FAILED", e);
        }
        pending = false;
        mc.stop();
    }

    private static void addSteps(Minecraft mc) {
        steps.add(() -> mc.setScreenAndShow(new ThemeDemoScreen()));
        shot(mc, "themes");

        String[] names = {"controls", "text-selection", "color-display", "layout-overlays", "generated-config"};
        steps.add(() -> mc.setScreenAndShow(gallery = new GalleryScreen()));
        for (int i = 0; i < names.length; i++) {
            int tab = i;
            steps.add(() -> gallery.tab().set(tab));
            shot(mc, "gallery-" + names[i]);
        }

        steps.add(() -> gallery.tab().set(1));
        steps.add(() -> {
            gallery.searchable().requestFocus();
            gallery.searchable().keyType('\0', UKeyboard.KEY_ENTER);
            Toasts.show(gallery.root(), "Saved your settings", Toast.Type.INFO, 60f);
            Toasts.show(gallery.root(), "Config exported to disk", Toast.Type.SUCCESS, 60f);
            Toasts.show(gallery.root(), "Restart to apply the changes", Toast.Type.WARNING, 60f);
            Toasts.show(gallery.root(), "Could not reach the server", Toast.Type.DANGER, 60f);
        });
        shot(mc, "overlays");
    }

    private static void shot(Minecraft mc, String name) {
        steps.add(() -> Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, message -> { }));
    }
}
