package dev.mwtty.mwui.component.hud;

import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.hud.VanillaElement;
import gg.essential.elementa.constraints.PixelConstraint;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * An item with its count and durability bar, as in an inventory slot. Only for a {@link dev.mwtty.mwui.hud.ModHud}:
 * Elementa screens cannot draw items.
 */
public class ItemView extends MWComponent implements VanillaElement {
    private final Supplier<ItemStack> item;
    private float size = 16f;
    private boolean decorations = true;

    public ItemView(ItemStack item) { this(() -> item); }

    /** Read every frame; may return an empty stack or null. */
    public ItemView(Supplier<ItemStack> item) {
        this.item = Objects.requireNonNull(item);
        size(16f);
    }

    /** Side in GUI pixels (16 by default, the size of a slot). */
    public ItemView size(float size) {
        this.size = size;
        getConstraints().setWidth(new PixelConstraint(size));
        getConstraints().setHeight(new PixelConstraint(size));
        return this;
    }

    /** Whether to show the count, durability and cooldown. On by default. */
    public ItemView decorations(boolean show) { decorations = show; return this; }

    @Override
    public void extractVanilla(GuiGraphicsExtractor graphics) {
        ItemStack stack = item.get();
        if (stack == null || stack.isEmpty()) return;
        graphics.pose().pushMatrix();
        try {
            graphics.pose().translate(getLeft(), getTop());
            graphics.pose().scale(size / 16f);
            // the game draws items at the size of a slot and stretches them: any other size is drawn apart
            if (!ItemPicture.extract(graphics, stack)) graphics.item(stack, 0, 0);
            if (decorations) graphics.itemDecorations(Minecraft.getInstance().font, stack, 0, 0);
        } finally {
            graphics.pose().popMatrix();
        }
    }
}
