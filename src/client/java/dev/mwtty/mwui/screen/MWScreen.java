package dev.mwtty.mwui.screen;

import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.core.Deferred;
import dev.mwtty.mwui.core.Screens;
import dev.mwtty.mwui.core.ThemeRoot;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Themes;
import gg.essential.elementa.ElementaVersion;
import gg.essential.elementa.WindowScreen;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;
import gg.essential.universal.UKeyboard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Base for MWUI screens: an Elementa window with a full-size {@link ThemeRoot} (add your content to
 * {@link #root()}). Esc closes the topmost overlay first, then calls {@link #onEscape()}; Tab starts keyboard
 * navigation. Closing goes through {@link #close()}, which is safe to call from any event.
 */
public class MWScreen extends WindowScreen {
    private final ThemeRoot root;
    private final Screen parent;

    public MWScreen() { this(Themes.DARK, null); }

    public MWScreen(Theme theme, Screen parent) {
        super(ElementaVersion.V10);
        this.parent = parent;
        root = new ThemeRoot(theme);
        root.getConstraints().setX(new PixelConstraint(0f));
        root.getConstraints().setY(new PixelConstraint(0f));
        root.getConstraints().setWidth(new RelativeConstraint(1f));
        root.getConstraints().setHeight(new RelativeConstraint(1f));
        getWindow().addChild(root);
    }

    public ThemeRoot root() { return root; }

    /** Esc with no overlay open. Closes the screen by default. */
    protected void onEscape() { close(); }

    /** Returns to the parent screen (or the game) at the end of the tick, never mid-event. */
    public void close() {
        if (parent == null) {
            Screens.closeLater();
        } else {
            Deferred.later(() -> Minecraft.getInstance().setScreenAndShow(parent));
        }
    }

    @Override
    public void onKeyPressed(int keyCode, char typedChar, UKeyboard.Modifiers modifiers) {
        if (keyCode == UKeyboard.KEY_ESCAPE) {
            MWComponent focused = root.getFocusManager().getFocused();
            if (focused != null && focused.capturesEscape()) { // e.g. a keybind waiting for a key: Esc is its input
                focused.keyType(typedChar, keyCode);
                return;
            }
            if (!root.closeTopOverlay()) onEscape();
            return; // swallowed: letting it through would also open the pause menu
        }
        if (keyCode == UKeyboard.KEY_TAB && root.getFocusManager().getFocused() == null) {
            root.getFocusManager().next(UKeyboard.isShiftKeyDown());
            return;
        }
        super.onKeyPressed(keyCode, typedChar, modifiers);
    }
}
