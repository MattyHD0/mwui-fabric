package dev.mwtty.mwui.test;

import dev.mwtty.mwui.component.button.Button;
import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.component.feedback.Toast;
import dev.mwtty.mwui.component.hud.Gauge;
import dev.mwtty.mwui.component.hud.HudPanel;
import dev.mwtty.mwui.component.hud.ItemView;
import dev.mwtty.mwui.component.hud.LiveText;
import dev.mwtty.mwui.component.hud.LiveValue;
import dev.mwtty.mwui.component.layout.Stack;
import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.hud.HudAnchor;
import dev.mwtty.mwui.hud.ModHud;
import dev.mwtty.mwui.hud.VanillaElement;
import dev.mwtty.mwui.theme.Themes;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.constraints.PixelConstraint;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** The overlays in the screenshots of the README, as three mods would have them. Its examples are this code: keep them the same. */
final class ShowcaseHud {
    static final ModHud STATUS = ModHud.create("mwui-status");
    static final ModHud GEAR = ModHud.create("mwui-gear").theme(Themes.MINECRAFTLY);
    static final ModHud QUEST = ModHud.create("mwui-quest").theme(Themes.PASTEL_BUBBLE);

    static int logs = 7;

    private static final Minecraft mc = Minecraft.getInstance();

    private ShowcaseHud() {}

    static void init() {
        STATUS.add("info", HudAnchor.TOP_LEFT, 6, 6, () -> new HudPanel().add(
            new LiveValue("FPS", () -> "" + mc.getFps(), 0.5f),
            new LiveValue("XYZ", () -> mc.player.blockPosition().toShortString()),
            new LiveValue("Day", () -> "" + mc.level.getOverworldClockTime() / 24000)));
        STATUS.add("vitals", HudAnchor.BOTTOM_LEFT, 6, 6, () -> new HudPanel().add(
            new Gauge(() -> mc.player.getHealth() / mc.player.getMaxHealth())
                .color(Tokens.SUCCESS).below(0.6f, Tokens.WARNING).below(0.3f, Tokens.DANGER)
                .label(() -> Math.round(mc.player.getHealth()) + " HP"),
            new Gauge(() -> mc.player.getFoodData().getFoodLevel() / 20.0)
                .color(Tokens.WARNING).label(() -> "Food")));
        STATUS.add("compass", HudAnchor.TOP, 0, 6, () -> new HudPanel().add(new Compass()));

        GEAR.add("armor", HudAnchor.RIGHT, 6, 0, () -> {
            HudPanel armor = new HudPanel();
            for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
                armor.add(Stack.horizontal().gap(4f).add(
                    new ItemView(() -> mc.player.getItemBySlot(slot)),
                    new LiveText(() -> durability(mc.player.getItemBySlot(slot)))));
            }
            return armor;
        }).visibleWhen(() -> mc.player.getArmorValue() > 0);

        QUEST.add("quest", HudAnchor.TOP_RIGHT, 6, 6, () -> new HudPanel().gap(5f).padding(8f).opacity(0.9f).add(
            Label.heading("Lumberjack"),
            Label.muted("Collect 10 oak logs"),
            new Gauge(() -> logs / 10.0).width(120f).label(() -> logs + " / 10"),
            new Button("Claim reward").size(Button.Size.SM)
                .onClick(() -> QUEST.notify("Come back with 10 logs", Toast.Type.WARNING))
        )).interactive(true);
    }

    private static String durability(ItemStack item) {
        if (!item.isDamageableItem()) return "-";
        return 100 - 100 * item.getDamageValue() / item.getMaxDamage() + "%";
    }

    /** The cardinal points, moving as the player turns. */
    static final class Compass extends MWComponent implements VanillaElement {
        private static final String[] POINTS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"}; // a yaw of 0 is south

        Compass() {
            getConstraints().setWidth(new PixelConstraint(140f));
            getConstraints().setHeight(new PixelConstraint(8f));
        }

        @Override
        public void extractVanilla(GuiGraphicsExtractor graphics) {
            for (int i = 0; i < POINTS.length; i++) {
                float angle = Mth.wrapDegrees(i * 45f - mc.player.getYRot());
                if (Math.abs(angle) > 85f) continue;
                int x = Math.round(getLeft() + getWidth() / 2f + angle * 0.75f - mc.font.width(POINTS[i]) / 2f);
                graphics.text(mc.font, POINTS[i], x, Math.round(getTop()), i % 2 == 0 ? 0xFFFFFFFF : 0xFF9CA3AF);
            }
        }
    }
}
