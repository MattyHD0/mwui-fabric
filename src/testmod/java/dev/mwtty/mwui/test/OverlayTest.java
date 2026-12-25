package dev.mwtty.mwui.test;

import dev.mwtty.mwui.component.color.ColorSwatch;
import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.component.feedback.OverlayBox;
import dev.mwtty.mwui.component.feedback.Tooltip;
import dev.mwtty.mwui.component.input.TextInput;
import dev.mwtty.mwui.component.layout.Stack;
import dev.mwtty.mwui.component.select.Dropdown;
import dev.mwtty.mwui.component.select.MultiSelect;
import dev.mwtty.mwui.component.toggle.Toggle;
import dev.mwtty.mwui.config.Option;
import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.screen.ConfigScreen;
import dev.mwtty.mwui.screen.MWScreen;
import dev.mwtty.mwui.theme.Themes;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.universal.UKeyboard;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.Color;
import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.stream.IntStream;

/**
 * What happens to an open popover when the screen changes under it, and to config screens once closed, checked in a
 * real client with {@code ./gradlew runOverlayTest}. Each step runs a few ticks after the previous one.
 */
final class OverlayTest {
    private static final Logger LOG = LoggerFactory.getLogger("mwui-overlay-test");
    private static final int TICKS_PER_STEP = 8;
    private static final List<String> FEW = List.of("Apple", "Banana", "Cherry");
    private static final List<String> MANY = IntStream.rangeClosed(1, 500).mapToObj(i -> "Item " + i).toList();

    private static final Deque<Runnable> steps = new ArrayDeque<>();
    private static boolean pending = Boolean.getBoolean("mwui.overlaytest");
    private static int wait = 40;
    private static MWScreen screen;
    private static Stack column, group;
    private static String test;

    private OverlayTest() {}

    static void tick(Minecraft mc) {
        if (!pending || mc.gui.overlay() != null || --wait > 0) return;
        wait = TICKS_PER_STEP;
        try {
            if (screen == null) {
                addTests();
                screen = new MWScreen(Themes.DARK, null);
                column = Stack.vertical().gap(6f);
                column.getConstraints().setX(new PixelConstraint(20f));
                column.getConstraints().setY(new PixelConstraint(20f));
                screen.root().addChild(column);
                mc.setScreenAndShow(screen);
                return;
            }
            check(mc.gui.screen() == screen && !screen.getWindow().getHasErrored(), "the screen keeps drawing");
            Runnable step = steps.poll();
            if (step != null) {
                step.run();
                return;
            }
            LOG.info("OVERLAYTEST,PASSED");
        } catch (RuntimeException e) {
            LOG.error("OVERLAYTEST,FAILED,{}", test, e);
        }
        pending = false;
        mc.stop();
    }

    private static void addTests() {
        removedWhileOpen("dropdown", new Dropdown<>(FEW, null).searchable(true));
        removedWhileOpen("plain dropdown", new Dropdown<>(FEW, null));
        removedWhileOpen("color swatch", new ColorSwatch(Color.RED));

        Dropdown<String> fading = new Dropdown<>(FEW, null);
        start("removed while closing", fading);
        steps.add(() -> press(fading));
        steps.add(() -> {
            screen.root().closeTopOverlay();
            column.removeChild(group);
        });
        steps.add(() -> check(overlays() == 0, "popover detached"));

        Tooltip tooltip = new Tooltip("hint");
        Label owner = new Label("owner");
        start("tooltip", owner);
        steps.add(() -> tooltip.show(owner));
        steps.add(() -> {
            check(overlays() == 1, "tooltip shown");
            column.removeChild(group);
        });
        steps.add(() -> check(!tooltip.isOpen() && overlays() == 0, "tooltip closed with its owner"));

        MultiSelect<String> select = new MultiSelect<>(List.of(), List.of("Saved"));
        start("multi select filled while open", select);
        steps.add(() -> press(adder(select)));
        steps.add(() -> {
            check(adder(select).isOpen(), "list open");
            select.setItems(MANY);
        });
        steps.add(() -> {
            check(adder(select).isOpen() && shows("Item 1"), "new items shown in the open list");
            check(!search().isFocused() && !search().input().isActive(), "search not focused on open");
            screen.onKeyPressed(0, '4', null);
        });
        steps.add(() -> {
            check(search().getText().equals("4") && search().input().isActive(), "typing goes to the search");
            screen.onKeyPressed(0, '2', null);
        });
        steps.add(() -> {
            check(search().getText().equals("42") && search().input().getText().equals("42"), "and continues there");
            check(shows("Item 42") && !shows("Item 1"), "list filtered");
            select.setItems(MANY.subList(0, 100));
        });
        steps.add(() -> {
            check(search().getText().equals("42") && shows("Item 42") && !shows("Item 142"), "filter kept with new items");
            screen.onKeyPressed(UKeyboard.KEY_ENTER, '\0', null);
        });
        steps.add(() -> {
            check(select.value().get().equals(List.of("Saved", "Item 42")), "picked");
            check(!adder(select).isOpen() && overlays() == 0, "list closed");
            select.setItems(List.of());
            press(adder(select));
        });
        steps.add(() -> {
            check(adder(select).isOpen() && search().getText().isEmpty(), "reopened empty");
            select.setItems(MANY);
            select.setItems(FEW);
        });
        steps.add(() -> {
            check(shows("Cherry"), "last items win");
            column.removeChild(group);
        });
        steps.add(() -> check(overlays() == 0, "popover detached"));

        configScreens();
    }

    /** Closed config screens are freed although their options live on, and one that is shown again still follows them. */
    private static void configScreens() {
        MWScreen[] reopened = new MWScreen[1];
        Option<Boolean> enabled = DemoSettings.spec().get("enabled");
        steps.add(() -> {
            test = "config screens";
            LOG.info("OVERLAYTEST,running,{}", test);
            show(reopened[0] = configScreen());
        });
        steps.add(() -> show(new MWScreen()));
        steps.add(() -> {
            System.gc();
            enabled.set(!enabled.get());
            show(reopened[0]);
        });
        steps.add(() -> {
            check(find(screen.root(), Toggle.class).value().get().equals(enabled.get()), "reopened screen follows its options");
            enabled.set(!enabled.get());
            check(find(screen.root(), Toggle.class).value().get().equals(enabled.get()), "and keeps following them");
            reopened[0] = null;
        });

        List<WeakReference<MWScreen>> closed = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            steps.add(() -> {
                show(configScreen());
                closed.add(new WeakReference<>(screen));
            });
        }
        steps.add(() -> show(new MWScreen()));
        steps.add(() -> {
            for (int i = 0; i < 20 && alive(closed) > 0; i++) {
                System.gc();
                try {
                    Thread.sleep(50);
                } catch (InterruptedException e) {
                    throw new IllegalStateException(e);
                }
            }
            LOG.info("OVERLAYTEST,closed config screens still in memory,{} of {}", alive(closed), closed.size());
            check(alive(closed) == 0, "closed config screens are freed");
        });
    }

    private static MWScreen configScreen() { return ConfigScreen.of(DemoSettings.spec(), null, null); }

    private static long alive(List<WeakReference<MWScreen>> screens) {
        return screens.stream().filter(s -> s.get() != null).count();
    }

    private static void show(MWScreen next) {
        screen = next;
        Minecraft.getInstance().setScreenAndShow(next);
    }

    private static void removedWhileOpen(String name, MWComponent control) {
        start(name + " removed while open", control);
        steps.add(() -> press(control));
        steps.add(() -> {
            check(overlays() == 1, "popover shown");
            column.removeChild(group);
        });
        steps.add(() -> {
            check(overlays() == 0, "popover closed with its anchor");
            column.add(group);
        });
        steps.add(() -> press(control));
        steps.add(() -> {
            check(overlays() == 1, "opens again after being put back");
            column.removeChild(group);
        });
        steps.add(() -> check(overlays() == 0, "popover closed again"));
    }

    /** Puts the control in a group below other components, so its position depends on them. */
    private static void start(String name, UIComponent control) {
        steps.add(() -> {
            test = name;
            LOG.info("OVERLAYTEST,running,{}", name);
            group = Stack.vertical().gap(6f).add(new Label(name), control);
            column.add(group);
        });
    }

    private static void press(MWComponent control) {
        control.requestFocus();
        control.keyType('\0', UKeyboard.KEY_ENTER);
    }

    @SuppressWarnings("unchecked")
    private static Dropdown<String> adder(MultiSelect<String> select) {
        return (Dropdown<String>) find(select, Dropdown.class);
    }

    private static TextInput search() { return find(screen.root(), TextInput.class); }

    private static <C> C find(UIComponent c, Class<C> type) {
        if (type.isInstance(c)) return type.cast(c);
        for (UIComponent child : c.getChildren()) {
            C found = find(child, type);
            if (found != null) return found;
        }
        return null;
    }

    private static long overlays() { return screen.root().getChildren().stream().filter(c -> c instanceof OverlayBox).count(); }

    private static boolean shows(String text) { return shows(screen.root(), text); }

    private static boolean shows(UIComponent c, String text) {
        if (c instanceof gg.essential.elementa.components.UIText t && t.getText().equals(text)) return true;
        return c.getChildren().stream().anyMatch(child -> shows(child, text));
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new IllegalStateException("expected: " + what);
    }
}
