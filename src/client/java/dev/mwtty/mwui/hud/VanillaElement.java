package dev.mwtty.mwui.hud;

import gg.essential.elementa.UIComponent;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * A component that draws with Minecraft's own graphics (items, maps, entities), which Elementa cannot. Only works
 * inside a {@link ModHud}. It is drawn over all the MWUI components of its element.
 */
public interface VanillaElement {
    /** Draw at the component's {@code getLeft()} / {@code getTop()}; the element's scale is already applied. */
    void extractVanilla(GuiGraphicsExtractor graphics);

    static void extractTree(UIComponent c, GuiGraphicsExtractor graphics) {
        if (c instanceof VanillaElement v) v.extractVanilla(graphics);
        for (UIComponent child : c.getChildren()) extractTree(child, graphics);
    }
}
