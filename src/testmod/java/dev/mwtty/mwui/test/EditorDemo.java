package dev.mwtty.mwui.test;

import dev.mwtty.mwui.component.button.Button;
import dev.mwtty.mwui.component.slider.Slider;
import dev.mwtty.mwui.hud.HudWidget;
import dev.mwtty.mwui.screen.MWScreen;
import gg.essential.elementa.UIComponent;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.io.File;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Records the HUD editor for the README: moves, resizes and groups the elements with the input a player would use,
 * and saves a frame every tick (20 per second). The {@code hudGif} task turns them into the GIF.
 */
final class EditorDemo {
    /** A screenshot does not include the cursor, so it is drawn. */
    private static final String[] CURSOR = {
        "#", "##", "#.#", "#..#", "#...#", "#....#", "#.....#", "#......#", "#.......#", "#........#", "#.....#####",
        "#..#..#", "#.# #..#", "##  #..#", "#    #..#", "     #..#", "      ##"};

    private static final Deque<Runnable> frames = new ArrayDeque<>();
    private static float x, y, fromX, fromY;
    private static float[] to;
    private static boolean pressed;
    private static String caption = "";
    private static File dir;
    private static int saved;

    private EditorDemo() {}

    static void start(Minecraft mc) {
        dir = new File(mc.gameDirectory, "editor-demo");
        File[] old = new File(dir, "screenshots").listFiles((d, name) -> name.endsWith(".png"));
        if (old != null) for (File frame : old) frame.delete();
        dir.mkdirs();

        ShowcaseHud.QUEST.setEnabled(false); // its corner is needed
        mc.setScreenAndShow(ShowcaseHud.STATUS.editor(null));
        ScreenEvents.afterExtract(mc.gui.screen()).register((screen, graphics, mouseX, mouseY, delta) -> draw(mc, graphics));
        x = 400f;
        y = 250f;
        HudTest.point(mc, x, y);
        script(mc);
    }

    /** Runs once per tick. False when there is nothing left to record. */
    static boolean frame(Minecraft mc) {
        Runnable next = frames.poll();
        if (next == null) return false;
        next.run();
        HudTest.point(mc, x, y);
        if (saved++ > 10) { // the first ones are still opening the editor
            Screenshot.grab(dir, String.format("%04d.png", saved - 11), mc.gameRenderer.mainRenderTarget(), 1, message -> { });
        }
        return true;
    }

    private static void script(Minecraft mc) {
        HudWidget info = ShowcaseHud.STATUS.widget("info"), vitals = ShowcaseHud.STATUS.widget("vitals"),
            compass = ShowcaseHud.STATUS.widget("compass");

        hold(20);
        say("Drag to move");
        move(12, () -> middle(info));
        press(mc);
        move(28, () -> new float[] {790f - info.width() / 2f, 10f + info.height() / 2f});
        release(mc);
        hold(6);

        say("Scroll to resize");
        for (int i = 0; i < 10; i++) scroll(mc, 1);
        hold(10);

        say("Edges and other elements snap");
        move(14, () -> middle(vitals));
        press(mc);
        move(26, () -> new float[] {7f + vitals.width() / 2f, 9f + vitals.height() / 2f});
        release(mc);
        hold(8);

        say("Or use the panel");
        click(mc, () -> center(find(mc, c -> c instanceof Button)));
        hold(6);
        move(12, () -> onSlider(mc, 0.2f));
        press(mc);
        move(22, () -> onSlider(mc, 0.5f));
        move(12, () -> onSlider(mc, 0.36f));
        release(mc);
        hold(6);
        click(mc, () -> center(find(mc, c -> c instanceof Button)));

        say("Select several at once");
        move(14, () -> new float[] {520f, 150f});
        press(mc);
        move(22, () -> new float[] {60f, 14f});
        release(mc);
        hold(8);
        move(10, () -> middle(compass));
        press(mc);
        move(26, () -> new float[] {x, y + 150f});
        release(mc);
        for (int i = 0; i < 6; i++) scroll(mc, -1);
        hold(12);

        say("Ctrl+Z to undo");
        for (int i = 0; i < 40; i++) {
            frames.add(() -> HudTest.key(mc, gg.essential.universal.UKeyboard.KEY_Z, com.mojang.blaze3d.platform.InputConstants.MOD_CONTROL));
        }
        hold(8);
        say("");
        click(mc, () -> new float[] {400f, 250f}); // nothing selected and where it started, so that it loops
        hold(10);
    }

    // ---- the player ----

    private static void hold(int ticks) { for (int i = 0; i < ticks; i++) frames.add(() -> { }); }

    private static void say(String text) { frames.add(() -> caption = text); }

    private static void move(int ticks, Supplier<float[]> target) {
        for (int i = 1; i <= ticks; i++) {
            float t = i / (float) ticks, eased = t * t * (3f - 2f * t);
            boolean first = i == 1;
            frames.add(() -> {
                if (first) {
                    fromX = x;
                    fromY = y;
                    to = target.get();
                }
                x = fromX + (to[0] - fromX) * eased;
                y = fromY + (to[1] - fromY) * eased;
            });
        }
        hold(2);
    }

    private static void press(Minecraft mc) {
        frames.add(() -> HudTest.button(mc, pressed = true));
        hold(2);
    }

    private static void release(Minecraft mc) {
        frames.add(() -> HudTest.button(mc, pressed = false));
        hold(2);
    }

    private static void click(Minecraft mc, Supplier<float[]> target) {
        move(14, target);
        press(mc);
        release(mc);
    }

    private static void scroll(Minecraft mc, double by) {
        frames.add(() -> HudTest.scroll(mc, by));
        hold(1);
    }

    // ---- where things are ----

    private static float[] middle(HudWidget w) { return new float[] {w.left() + w.width() / 2f, w.top() + w.height() / 2f}; }

    private static float[] center(UIComponent c) { return new float[] {c.getLeft() + c.getWidth() / 2f, c.getTop() + c.getHeight() / 2f}; }

    static float[] onSlider(Minecraft mc, float fraction) {
        UIComponent slider = find(mc, c -> c instanceof Slider);
        return new float[] {slider.getLeft() + 7f + (slider.getWidth() - 58f) * fraction, slider.getTop() + slider.getHeight() / 2f};
    }

    private static UIComponent find(Minecraft mc, Predicate<UIComponent> what) {
        Deque<UIComponent> queue = new ArrayDeque<>(((MWScreen) mc.gui.screen()).root().getChildren());
        while (!queue.isEmpty()) { // nearest to the root first
            UIComponent c = queue.poll();
            if (what.test(c)) return c;
            queue.addAll(c.getChildren());
        }
        throw new IllegalStateException("not in the editor");
    }

    // ---- drawn over the editor ----

    private static void draw(Minecraft mc, GuiGraphicsExtractor graphics) {
        graphics.nextStratum();
        if (!caption.isEmpty()) {
            int width = mc.font.width(caption), left = (graphics.guiWidth() - width) / 2, top = graphics.guiHeight() - 76;
            graphics.fill(left - 7, top - 5, left + width + 7, top + 13, 0xD0000000);
            graphics.text(mc.font, caption, left, top, 0xFFFFFFFF);
        }
        int cx = Math.round(x), cy = Math.round(y);
        for (int row = 0; row < CURSOR.length; row++) {
            for (int col = 0; col < CURSOR[row].length(); col++) {
                char c = CURSOR[row].charAt(col);
                if (c == ' ') continue;
                graphics.fill(cx + col, cy + row, cx + col + 1, cy + row + 1, c == '#' ? 0xFF000000 : pressed ? 0xFF7DB4FF : 0xFFFFFFFF);
            }
        }
    }
}
