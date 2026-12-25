package dev.mwtty.mwui.test;

import dev.mwtty.mwui.component.feedback.Toast;
import dev.mwtty.mwui.component.feedback.Toasts;
import dev.mwtty.mwui.config.ConfigSpec;
import dev.mwtty.mwui.screen.ConfigScreen;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Themes;
import gg.essential.universal.UKeyboard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Set;

/**
 * Takes the screenshots of the README: {@code ./gradlew updateScreenshots} opens a client at 1600x900 and GUI scale 2,
 * saves each screen and closes.
 */
final class Showcase {
    private static final Logger LOG = LoggerFactory.getLogger("mwui-showcase");
    /** Enough for the animations to end. */
    private static final int TICKS_PER_STEP = 15;

    private static final Deque<Runnable> steps = new ArrayDeque<>();
    static final boolean RUNNING = Boolean.getBoolean("mwui.showcase");
    private static boolean pending = RUNNING, started, joining, recording;
    private static int wait = 40;
    private static final long SEED = Long.getLong("mwui.showcase.seed", 1L);
    private static int settingsShots;
    private static GalleryScreen gallery;

    private Showcase() {}

    static void tick(Minecraft mc) {
        if (!pending || mc.gui.overlay() != null) return;
        if (recording) {
            recording = EditorDemo.frame(mc);
            return;
        }
        if (--wait > 0) return;
        wait = TICKS_PER_STEP;
        try {
            if (!started) {
                started = true;
                LiveTests.useStandardScreen(mc);
                addSteps(mc);
                return;
            }
            if (joining) {
                if (mc.player == null || mc.level == null || mc.gui.screen() != null) return;
                joining = false;
                wait = 160; // the terrain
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

        // one screen in four themes, which the settingsImage task puts together
        for (Theme theme : List.of(Themes.DARK, Themes.PASTEL_BUBBLE, Themes.PASTEL_CLOUD, Themes.MINECRAFTLY)) {
            ConfigSpec settings = ShowcaseSettings.create();
            steps.add(() -> mc.setScreenAndShow(new ConfigScreen(settings, null, null, theme)));
            steps.add(() -> settings.<Integer>get("distance").set(20)); // for the restart note
            shot(mc, "settings-" + ++settingsShots);
        }

        steps.add(() -> joinWorld(mc));
        steps.add(() -> { }); // runs as soon as the world is there, and the next one once it is drawn
        steps.add(() -> {
            mc.getTutorial().setStep(TutorialSteps.NONE);
            var server = mc.getSingleplayerServer();
            server.execute(() -> { // the spawn point is not always the same
                var player = server.getPlayerList().getPlayers().getFirst();
                player.teleportTo(player.level(), 169.5, 70, 151.5, Set.of(), 0f, 0f, true);
            });
            wear(mc, EquipmentSlot.HEAD, Items.DIAMOND_HELMET, 0.1f);
            wear(mc, EquipmentSlot.CHEST, Items.IRON_CHESTPLATE, 0.45f);
            wear(mc, EquipmentSlot.LEGS, Items.GOLDEN_LEGGINGS, 0.7f);
            wear(mc, EquipmentSlot.FEET, Items.DIAMOND_BOOTS, 0.25f);
            wear(mc, EquipmentSlot.MAINHAND, Items.IRON_AXE, 0f);
            ShowcaseHud.STATUS.resetLayout(); // what an interrupted recording left
            ShowcaseHud.QUEST.notify("+1 oak log", Toast.Type.SUCCESS, 60f);
        });
        steps.add(() -> { });
        steps.add(() -> {
            mc.player.setHealth(14f);
            mc.player.getFoodData().setFoodLevel(17);
            mc.gui.toastManager().clear(); // the advancements for the armor
            mc.gui.hud.getChat().clearMessages(true);
        });
        steps.add(() -> { });
        shot(mc, "hud");
        steps.add(() -> {
            // still clouds and leaves, for a smaller GIF
            mc.getSingleplayerServer().execute(() -> mc.getSingleplayerServer().tickRateManager().setFrozen(true));
            EditorDemo.start(mc);
            recording = true;
        });
        steps.add(() -> { }); // the last frames are being written
        steps.add(() -> { });
    }

    /** The same place every time. */
    private static void joinWorld(Minecraft mc) {
        joining = true;
        File[] old = new File(mc.gameDirectory, "saves").listFiles((dir, name) -> name.startsWith("showcase-"));
        if (old != null) for (File world : old) FileUtils.deleteQuietly(world);
        mc.createWorldOpenFlows().createFreshLevel("showcase-" + System.currentTimeMillis(),
            new LevelSettings("Showcase", GameType.SURVIVAL, new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT),
            new WorldOptions(SEED, true, false), WorldPresets::createNormalWorldDimensions, null);
    }

    private static void wear(Minecraft mc, EquipmentSlot slot, Item item, float worn) {
        ItemStack stack = new ItemStack(item);
        stack.setDamageValue(Math.round(stack.getMaxDamage() * worn));
        // on the server, which is the one that works out the armor points
        var server = mc.getSingleplayerServer();
        server.execute(() -> server.getPlayerList().getPlayers().getFirst().setItemSlot(slot, stack));
    }

    private static void shot(Minecraft mc, String name) {
        steps.add(() -> Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, message -> { }));
    }
}
