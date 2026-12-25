package dev.mwtty.mwui.test;

import dev.mwtty.mwui.component.button.Button;
import dev.mwtty.mwui.component.feedback.Toast;
import dev.mwtty.mwui.component.hud.Gauge;
import dev.mwtty.mwui.component.hud.HudPanel;
import dev.mwtty.mwui.component.hud.ItemView;
import dev.mwtty.mwui.component.hud.LiveText;
import dev.mwtty.mwui.component.hud.LiveValue;
import dev.mwtty.mwui.component.select.Dropdown;
import dev.mwtty.mwui.component.toggle.Toggle;
import dev.mwtty.mwui.hud.HudAnchor;
import dev.mwtty.mwui.hud.HudPlacement;
import dev.mwtty.mwui.hud.ModHud;
import dev.mwtty.mwui.theme.Themes;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.constraints.PixelConstraint;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;

import java.util.List;
import java.util.Locale;

/** Two overlays, as two different mods would have them. Off until {@code /mwui hud}. */
final class DemoHud {
    static final ModHud MAIN = ModHud.create("mwui-test");
    static final ModHud OTHER = ModHud.create("mwui-test-other").theme(Themes.PASTEL_DUSK);

    static Button button;
    static Toggle toggle;
    static Dropdown<String> dropdown;

    private DemoHud() {}

    static void init() {
        Minecraft mc = Minecraft.getInstance();
        MAIN.setEnabled(false);
        OTHER.setEnabled(false);

        MAIN.add("info", HudAnchor.TOP_LEFT, 4, 4, () -> new HudPanel().add(
            new LiveValue("FPS", () -> String.valueOf(mc.getFps()), 0.5f),
            new LiveValue("XYZ", () -> {
                LocalPlayer p = player();
                return String.format(Locale.ROOT, "%.1f / %.1f / %.1f", p.getX(), p.getY(), p.getZ());
            }))).title("Coordinates");
        MAIN.add("vitals", HudAnchor.BOTTOM_LEFT, 4, 4, () -> new HudPanel().add(
            new Gauge(() -> player().getHealth() / player().getMaxHealth())
                .color(Tokens.SUCCESS).below(0.6f, Tokens.WARNING).below(0.3f, Tokens.DANGER)
                .label(() -> Math.round(player().getHealth()) + " HP"),
            new Gauge(() -> player().getFoodData().getFoodLevel() / 20d).color(Tokens.WARNING)));
        MAIN.add("equipment", HudAnchor.RIGHT, 4, 0, () -> {
            HudPanel equipment = HudPanel.row();
            for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND)) {
                equipment.add(new ItemView(() -> player().getItemBySlot(slot)));
            }
            return equipment;
        });
        MAIN.add("clock", HudAnchor.TOP, 0, 4, () -> new LiveText(() -> "Day " + player().level().getOverworldClockTime() / 24000L).shadow(true));

        MAIN.add("controls", new HudPlacement(HudAnchor.TOP_RIGHT, 4, 4, 1.5f), () -> {
            button = new Button("Notify", Button.Variant.PRIMARY).size(Button.Size.SM)
                .onClick(() -> MAIN.notify("Clicked from the HUD", Toast.Type.SUCCESS));
            toggle = new Toggle(false);
            dropdown = new Dropdown<>(List.of("One", "Two", "Three"), "One");
            dropdown.getConstraints().setWidth(new PixelConstraint(80f));
            return new HudPanel().add(button, toggle, dropdown);
        }).interactive(true);

        OTHER.add("status", HudAnchor.LEFT, 4, 0, () -> new HudPanel().add(new LiveText(() -> "Another mod")));
    }

    private static LocalPlayer player() { return Minecraft.getInstance().player; }
}
