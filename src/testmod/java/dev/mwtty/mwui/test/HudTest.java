package dev.mwtty.mwui.test;

import dev.mwtty.mwui.component.feedback.Toast;
import dev.mwtty.mwui.component.hud.HudPanel;
import dev.mwtty.mwui.component.hud.ItemView;
import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.hud.HudAnchor;
import dev.mwtty.mwui.hud.HudPlacement;
import dev.mwtty.mwui.hud.HudWidget;
import dev.mwtty.mwui.hud.ModHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * The HUD overlays in a real world: {@code ./gradlew runHudTest} creates a flat world, plays through the steps and
 * closes. Screenshots of each one end up in {@code run/hud-test/screenshots}.
 */
final class HudTest {
    private static final Logger LOG = LoggerFactory.getLogger("mwui-hud-test");
    private static final int TICKS_PER_STEP = 8;

    private static final Deque<Runnable> steps = new ArrayDeque<>();
    private static boolean pending = Boolean.getBoolean("mwui.hudtest"), started, joined;
    private static int wait = 40;
    private static String test = "start";
    private static int draws;
    private static HudPlacement layoutBefore;
    private static float leftBefore;

    private HudTest() {}

    static void tick(Minecraft mc) {
        if (!pending || mc.gui.overlay() != null || --wait > 0) return;
        wait = TICKS_PER_STEP;
        try {
            if (!started) {
                started = true;
                LiveTests.useStandardScreen(mc);
                DemoHud.MAIN.resetLayout(); // what an earlier run saved was loaded with the mod
                Files.deleteIfExists(layoutFile());
                mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);
                java.io.File[] old = new java.io.File(mc.gameDirectory, "saves").listFiles((dir, name) -> name.startsWith("hud-test-"));
                if (old != null) for (java.io.File world : old) org.apache.commons.io.FileUtils.deleteQuietly(world);
                mc.createWorldOpenFlows().createFreshLevel("hud-test-" + System.currentTimeMillis(),
                    new LevelSettings("HUD test", GameType.SURVIVAL, LevelSettings.DifficultySettings.DEFAULT, true, WorldDataConfiguration.DEFAULT),
                    WorldOptions.testWorldWithRandomSeed(), WorldPresets::createTestWorldDimensions, null);
                return;
            }
            if (!joined) {
                if (mc.player == null || mc.level == null || mc.gui.screen() != null) return;
                joined = true;
                addSteps(mc);
                wait = 40;
                return;
            }
            Runnable step = steps.poll();
            if (step != null) {
                step.run();
                return;
            }
            LOG.info("HUDTEST,PASSED");
        } catch (Exception e) {
            LOG.error("HUDTEST,FAILED,{}", test, e);
        }
        pending = false;
        mc.stop();
    }

    private static Path layoutFile() {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("mwui-test-hud.json");
    }

    private static void addSteps(Minecraft mc) {
        ModHud main = DemoHud.MAIN, other = DemoHud.OTHER;
        step("both overlays", () -> {
            mc.player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
            ItemStack chest = new ItemStack(Items.IRON_CHESTPLATE);
            chest.setDamageValue(120);
            mc.player.setItemSlot(EquipmentSlot.CHEST, chest);
            mc.player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.TORCH, 42));
            main.setEnabled(true);
            other.setEnabled(true);
        });
        then(() -> {
            HudWidget controls = main.widget("controls"), clock = main.widget("clock");
            near(controls.left() + controls.width(), screenW() - 4f, "right anchor keeps its margin when scaled");
            near(clock.left() + clock.width() / 2f, screenW() / 2f, "centred");
            check(other.widget("status").width() > 20f, "second overlay drawn");
            shot(mc, "1-hud");
        });

        step("large items", () -> {
            main.setEnabled(false);
            other.add("items", new HudPlacement(HudAnchor.CENTER, 0, 0, 1.25f), () -> {
                HudPanel items = HudPanel.row();
                for (var item : java.util.List.of(Items.PLAYER_HEAD, Items.DRAGON_HEAD, Items.GRASS_BLOCK, Items.DIAMOND_SWORD, Items.CLOCK)) {
                    items.add(new ItemView(new ItemStack(item)).size(64f));
                }
                ItemStack worn = new ItemStack(Items.IRON_CHESTPLATE);
                worn.setDamageValue(120);
                return items.add(new ItemView(worn).size(40f), new ItemView(new ItemStack(Items.TORCH, 42)));
            });
        });
        then(() -> {
            check(!other.widget("items").hasFailed(), "large items drawn");
            shot(mc, "1b-large-items");
        });
        then(() -> {
            other.remove("items");
            main.setEnabled(true);
        });

        step("an element that throws", () -> {
            other.add("broken", HudAnchor.CENTER, 0, 0, () -> new MWComponent() {
                @Override protected void onFrame() { throw new IllegalStateException("on purpose"); }
            });
        });
        then(() -> {
            check(other.widget("broken").hasFailed(), "broken element disabled");
            check(!other.widget("status").hasFailed() && !main.widget("info").hasFailed(), "the others go on");
            other.remove("broken");
        });

        step("not interactive while playing", () -> mouse(mc, DemoHud.toggle, main.widget("controls")));
        then(() -> check(!DemoHud.toggle.isHovering(), "no hover without a cursor"));

        step("clicks with the chat open", () -> mc.setScreenAndShow(new ChatScreen("", false)));
        then(() -> mouse(mc, DemoHud.toggle, main.widget("controls")));
        then(() -> {
            check(DemoHud.toggle.isHovering(), "hover follows the scale");
            double x = mc.mouseHandler.xpos;
            real(mc, "onButton", new Class<?>[] {long.class, MouseButtonInfo.class, int.class}, mc.getWindow().handle(), new MouseButtonInfo(0, 0), 1);
            real(mc, "onButton", new Class<?>[] {long.class, MouseButtonInfo.class, int.class}, mc.getWindow().handle(), new MouseButtonInfo(0, 0), 0);
            mc.mouseHandler.grabMouse();
            check(!DemoHud.toggle.value().get() && mc.mouseHandler.xpos == x && !mc.mouseHandler.isMouseGrabbed(), "the real mouse is ignored");
            button(mc, true);
            button(mc, false);
        });
        then(() -> {
            check(DemoHud.toggle.value().get(), "toggle switched");
            check(mc.gui.screen() instanceof ChatScreen, "chat still open");
            mouse(mc, DemoHud.button, main.widget("controls"));
        });
        then(() -> {
            button(mc, true);
            button(mc, false);
            other.notify("From the other mod", Toast.Type.INFO);
        });
        then(() -> mouse(mc, DemoHud.dropdown, main.widget("controls")));
        then(() -> {
            button(mc, true);
            button(mc, false);
        });
        then(() -> {
            check(DemoHud.dropdown.isOpen(), "list open");
            shot(mc, "2-chat");
            HudWidget controls = main.widget("controls"); // second row of the list, which is drawn under the control
            float s = controls.placement().scale();
            point(mc, (DemoHud.dropdown.getLeft() + 20f) * s, (DemoHud.dropdown.getBottom() + 4f + 5f + 27f) * s);
        });
        then(() -> {
            button(mc, true);
            button(mc, false);
        });
        then(() -> {
            check("Two".equals(DemoHud.dropdown.getValue()), "picked from the list, not " + DemoHud.dropdown.getValue());
            check(!DemoHud.dropdown.isOpen(), "list closed after picking");
            mouse(mc, DemoHud.dropdown, main.widget("controls"));
        });
        then(() -> {
            button(mc, true);
            button(mc, false);
        });
        then(() -> {
            check(DemoHud.dropdown.isOpen(), "opens again");
            mc.setScreenAndShow(null);
        });
        then(() -> check(!DemoHud.dropdown.isOpen(), "list closed with the chat"));

        step("hidden with F1", () -> {
            other.add("counter", HudAnchor.BOTTOM, 0, 60, () -> new dev.mwtty.mwui.component.hud.LiveText(() -> "drawn " + ++draws));
        });
        then(() -> {
            check(draws > 0, "counter drawn");
            hideGui(mc, true);
        });
        then(() -> draws = 0);
        then(() -> {
            check(draws == 0, "nothing drawn with the HUD hidden");
            other.visibleWhenGuiHidden(true);
        });
        then(() -> {
            check(draws > 0, "drawn when the mod asks for it");
            other.visibleWhenGuiHidden(false);
            hideGui(mc, false);
            other.remove("counter");
        });

        step("health colours", () -> mc.player.setHealth(5f));
        then(() -> shot(mc, "3-low-health"));

        step("editor", () -> mc.setScreenAndShow(main.editor(null)));
        then(() -> check(lastToggle(editorRoot(mc)) == null, "the panel starts closed"));
        clickGear(mc);
        then(() -> {
            check(lastToggle(editorRoot(mc)) != null, "the gear opens it");
            shot(mc, "4b-panel");
        });
        clickGear(mc);
        then(() -> check(lastToggle(editorRoot(mc)) == null, "and closes it"));
        HudWidget info = main.widget("info");
        then(() -> {
            shot(mc, "4-editor");
            point(mc, info.left() + 5f, info.top() + 5f);
            button(mc, true);
        });
        then(() -> point(mc, screenW() - 70f, screenH() / 2f + 10f));
        then(() -> {
            shot(mc, "5-dragging");
            button(mc, false);
        });
        then(() -> {
            check(info.placement().anchor() == HudAnchor.RIGHT, "anchored to the nearest edge, not " + info.placement());
            point(mc, info.left() + 5f, info.top() + 5f);
            scroll(mc);
            check(info.placement().scale() > 1f, "the wheel resizes the selected element");
        });
        then(() -> {
            HudPlacement before = info.placement();
            key(mc, gg.essential.universal.UKeyboard.KEY_LEFT, com.mojang.blaze3d.platform.InputConstants.MOD_SHIFT);
            check(!info.placement().equals(before), "arrow keys move the selected element");
            layoutBefore = before;
            leftBefore = info.left();
        });
        then(() -> {
            near(info.left(), leftBefore - 10f, "ten pixels with Shift");
            key(mc, gg.essential.universal.UKeyboard.KEY_Z, com.mojang.blaze3d.platform.InputConstants.MOD_CONTROL);
            check(info.placement().equals(layoutBefore), "Ctrl+Z undoes it");
            main.widget("clock").setHidden(true);
        });
        then(() -> {
        });
        clickGear(mc);
        then(() -> {
            shot(mc, "6-moved");
            HudWidget clock = main.widget("clock");
            point(mc, clock.left() + 5f, clock.top() + 5f);
            float shown = clock.placement().scale();
            scroll(mc);
            check(clock.placement().scale() > shown, "a hidden element can be edited while shown");
        });
        clickShowHidden(mc);
        then(() -> {
            HudWidget clock = main.widget("clock");
            point(mc, clock.left() + 5f, clock.top() + 5f);
            shot(mc, "6b-without-hidden");
            float before = clock.placement().scale();
            scroll(mc);
            check(clock.placement().scale() == before, "and is out of the way otherwise");
        });
        clickShowHidden(mc);
        then(() -> {
            shot(mc, "6c-with-hidden");
            mc.setScreenAndShow(null);
        });
        then(() -> {
            try {
                String saved = Files.readString(layoutFile());
                check(saved.contains("\"info\"") && saved.contains("\"hidden\": true") && !saved.contains("vitals"), "only changes saved: " + saved);
            } catch (java.io.IOException e) {
                throw new IllegalStateException(e);
            }
            HudPlacement before = info.placement();
            main.remove("info");
            HudWidget again = main.add("info", HudAnchor.TOP_LEFT, 4, 4, info::content);
            check(again.placement().equals(before), "saved placement used when added again");
            shot(mc, "7-after");
        });
        HudWidget vitals = main.widget("vitals"), gear = main.widget("equipment");
        step("several elements at once", () -> {
            main.resetLayout();
            mc.setScreenAndShow(main.editor(null));
        });
        then(() -> {
            point(mc, 200f, screenH() / 2f - 40f); // a rectangle from the empty middle to the top left corner
            button(mc, true);
        });
        then(() -> point(mc, 20f, 10f));
        then(() -> {
            shot(mc, "9-rectangle");
            button(mc, false);
            HudWidget top = main.widget("info");
            point(mc, top.left() + 5f, top.top() + 5f);
        });
        then(() -> {
            scroll(mc);
            check(main.widget("info").placement().scale() > 1f && vitals.placement().scale() == 1f, "only what the rectangle touches");
            key(mc, gg.essential.universal.UKeyboard.KEY_Z, com.mojang.blaze3d.platform.InputConstants.MOD_CONTROL);
            key(mc, gg.essential.universal.UKeyboard.KEY_A, com.mojang.blaze3d.platform.InputConstants.MOD_CONTROL);
            point(mc, vitals.left() + 5f, vitals.top() + 5f);
        });
        then(() -> {
            float controls = main.widget("controls").placement().scale();
            handler(mc, "onScroll", new Class<?>[] {long.class, double.class, double.class}, mc.getWindow().handle(), 0d, -1d);
            near(vitals.placement().scale(), 0.95f, "smaller");
            check(Math.abs(gear.placement().scale() - 0.95f) < 0.001f, "all of them: " + gear.placement());
            check(Math.abs(main.widget("controls").placement().scale() - controls * 0.95f) < 0.001f, "in proportion");
        });
        then(() -> {
            shot(mc, "10-group");
            scroll(mc);
            near(vitals.placement().scale(), 1f, "the wheel keeps its element");
            handler(mc, "onScroll", new Class<?>[] {long.class, double.class, double.class}, mc.getWindow().handle(), 0d, -1d);
        });
        then(() -> {
            point(mc, vitals.left() + 5f, vitals.top() + 5f);
            leftBefore = gear.left() - vitals.left();
            layoutBefore = vitals.placement();
            button(mc, true);
        });
        then(() -> point(mc, vitals.left() + 15f, vitals.top() - 3f));
        then(() -> {
            button(mc, false);
            check(!vitals.placement().equals(layoutBefore), "dragging one moves it");
            near(gear.left() - vitals.left(), leftBefore, "and the rest with it");
            key(mc, gg.essential.universal.UKeyboard.KEY_Z, com.mojang.blaze3d.platform.InputConstants.MOD_CONTROL);
            check(vitals.placement().equals(layoutBefore), "undone together");
            main.resetLayout();
            LiveTests.HELD.add(gg.essential.universal.UKeyboard.KEY_LCONTROL);
        });
        then(() -> point(mc, gear.left() + 5f, gear.top() + 5f));
        then(() -> { // takes it out of the selection, which still has all of them
            button(mc, true);
            button(mc, false);
            LiveTests.HELD.clear();
            point(mc, vitals.left() + 5f, vitals.top() + 5f);
        });
        then(() -> {
            handler(mc, "onScroll", new Class<?>[] {long.class, double.class, double.class}, mc.getWindow().handle(), 0d, -1d);
            check(vitals.placement().scale() < 1f && gear.placement().scale() == 1f, "Ctrl+click removes one from the selection");
            main.resetLayout();
            mc.setScreenAndShow(null);
        });
        step("one undo for a whole slider drag", () -> mc.setScreenAndShow(main.editor(null)));
        then(() -> point(mc, vitals.left() + 5f, vitals.top() + 5f));
        then(() -> {
            button(mc, true);
            button(mc, false);
        });
        clickGear(mc);
        then(() -> {
            onSlider(mc, 0.3f);
            button(mc, true);
        });
        then(() -> onSlider(mc, 0.5f));
        then(() -> onSlider(mc, 0.8f));
        then(() -> {
            button(mc, false);
            check(vitals.placement().scale() > 2f, "the slider resizes: " + vitals.placement());
        });
        then(() -> {
            key(mc, gg.essential.universal.UKeyboard.KEY_Z, com.mojang.blaze3d.platform.InputConstants.MOD_CONTROL);
            near(vitals.placement().scale() * 100f, 100f, "size after one undo");
            main.resetLayout();
            mc.setScreenAndShow(null);
        });
        step("from the settings screen", () -> mc.setScreenAndShow(
            dev.mwtty.mwui.screen.ConfigScreen.of(DemoSettings.spec(), DemoSettings.manager(), null).hud(main)));
        then(() -> shot(mc, "8-settings"));
        then(() -> mc.setScreenAndShow(null));
        step("reset", main::resetLayout);
        then(() -> check(main.widget("info").placement().anchor() == HudAnchor.TOP_LEFT && !main.widget("clock").isHidden(), "defaults"));
        step("an empty panel", () -> other.add("empty", HudAnchor.CENTER, 0, 0, HudPanel::new));
        then(() -> check(!other.widget("empty").hasFailed(), "an empty panel is fine"));
    }

    private static void step(String name, Runnable action) {
        steps.add(() -> {
            test = name;
            LOG.info("HUDTEST,running,{}", name);
            action.run();
        });
    }

    private static void then(Runnable action) { steps.add(action); }

    private static void scroll(Minecraft mc) { scroll(mc, 1d); }

    static void scroll(Minecraft mc, double by) {
        handler(mc, "onScroll", new Class<?>[] {long.class, double.class, double.class}, mc.getWindow().handle(), 0d, by);
    }

    private static gg.essential.elementa.UIComponent editorRoot(Minecraft mc) {
        return ((dev.mwtty.mwui.screen.MWScreen) mc.gui.screen()).root();
    }

    private static void clickGear(Minecraft mc) {
        then(() -> {
            for (var c : editorRoot(mc).getChildren()) {
                if (c instanceof dev.mwtty.mwui.component.button.Button b) point(mc, b.getLeft() + b.getWidth() / 2f, b.getTop() + b.getHeight() / 2f);
            }
        });
        then(() -> {
            button(mc, true);
            button(mc, false);
        });
    }

    private static void onSlider(Minecraft mc, float fraction) {
        float[] at = EditorDemo.onSlider(mc, fraction);
        point(mc, at[0], at[1]);
    }

    /** The last switch of the editor's panel. */
    private static void clickShowHidden(Minecraft mc) {
        then(() -> {
            MWComponent last = lastToggle(editorRoot(mc));
            point(mc, last.getLeft() + last.getWidth() / 2f, last.getTop() + last.getHeight() / 2f);
        });
        then(() -> {
            button(mc, true);
            button(mc, false);
        });
    }

    private static MWComponent lastToggle(gg.essential.elementa.UIComponent in) {
        MWComponent last = in instanceof dev.mwtty.mwui.component.toggle.Toggle t ? t : null;
        for (var child : in.getChildren()) {
            MWComponent found = lastToggle(child);
            if (found != null) last = found;
        }
        return last;
    }

    static void key(Minecraft mc, int key, int modifiers) {
        mc.gui.screen().keyPressed(new net.minecraft.client.input.KeyEvent(key, key, modifiers));
    }

    private static void hideGui(Minecraft mc, boolean hidden) {
        try {
            var field = net.minecraft.client.gui.Hud.class.getDeclaredField("isHidden");
            field.setAccessible(true);
            field.setBoolean(mc.gui.hud, hidden);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static float screenW() { return Minecraft.getInstance().getWindow().getGuiScaledWidth(); }

    private static float screenH() { return Minecraft.getInstance().getWindow().getGuiScaledHeight(); }

    /** Puts the cursor on the middle of a component, whose coordinates do not include the element's scale. */
    private static void mouse(Minecraft mc, MWComponent c, HudWidget in) {
        float s = in.placement().scale();
        point(mc, (c.getLeft() + c.getWidth() / 2f) * s, (c.getTop() + c.getHeight() / 2f) * s);
    }

    static void point(Minecraft mc, float x, float y) {
        double scale = mc.getWindow().getScreenWidth() / (double) screenW();
        mc.mouseHandler.xpos = x * scale;
        mc.mouseHandler.ypos = y * scale;
    }

    static void button(Minecraft mc, boolean down) {
        handler(mc, "onButton", new Class<?>[] {long.class, MouseButtonInfo.class, int.class},
            mc.getWindow().handle(), new MouseButtonInfo(0, 0), down ? 1 : 0);
    }

    private static void handler(Minecraft mc, String name, Class<?>[] types, Object... args) {
        LiveTests.simulate(() -> real(mc, name, types, args));
    }

    /** What the window calls for real mouse input. Private in 26.2. */
    private static void real(Minecraft mc, String name, Class<?>[] types, Object... args) {
        try {
            var method = net.minecraft.client.MouseHandler.class.getDeclaredMethod(name, types);
            method.setAccessible(true);
            method.invoke(mc.mouseHandler, args);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, message -> { });
    }

    private static void near(float actual, float expected, String what) {
        check(Math.abs(actual - expected) < 1f, what + ": " + actual + ", expected " + expected);
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new IllegalStateException("expected: " + what);
    }
}
