package dev.mwtty.mwui.screen;

import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.core.OffscreenScreens;
import dev.mwtty.mwui.core.Screens;
import dev.mwtty.mwui.core.ThemeRoot;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Themes;
import gg.essential.elementa.ElementaVersion;
import gg.essential.elementa.WindowScreen;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;
import gg.essential.universal.UKeyboard;
import gg.essential.universal.UScreen;
import net.minecraft.client.gui.screens.Screen;

/**
 * Base for MWUI screens: an Elementa window with a full-size {@link ThemeRoot} (add your content to
 * {@link #root()}). Esc closes the topmost overlay first, then calls {@link #onEscape()}; Tab starts keyboard
 * navigation. Closing goes through {@link #close()}, which is safe to call from any event.
 *
 * <p>It can also be drawn without being open, by calling {@code extractRenderState} from another screen. Then MWUI
 * frees it once it stops being drawn, which calls {@code onScreenClose}.
 */
public class MWScreen extends WindowScreen {
    private final ThemeRoot root;
    private final Screen parent;

    public MWScreen() { this(Themes.DARK, null); }

    public MWScreen(Theme theme, Screen parent) { this(theme, parent, true); }

    /** @param drawBackground false leaves out the blurred and darkened background, so the game stays visible behind */
    protected MWScreen(Theme theme, Screen parent, boolean drawBackground) {
        super(ElementaVersion.V10, true, drawBackground);
        // Always on since Minecraft 26.3, off by default before. MWUI only draws through it: without it the boxes are invisible.
        setUseElementaRenderer(true);
        this.parent = parent;
        root = new ThemeRoot(theme);
        root.getConstraints().setX(new PixelConstraint(0f));
        root.getConstraints().setY(new PixelConstraint(0f));
        root.getConstraints().setWidth(new RelativeConstraint(1f));
        root.getConstraints().setHeight(new RelativeConstraint(1f));
        getWindow().addChild(root);
    }

    public ThemeRoot root() { return root; }

    @Override
    public UScreen.RenderState uExtractRenderState(int mouseX, int mouseY, float delta) {
        OffscreenScreens.drawn(this);
        return super.uExtractRenderState(mouseX, mouseY, delta);
    }

    /** Esc with no overlay open. Closes the screen by default. */
    protected void onEscape() { close(); }

    /** Returns to the parent screen (or the game) at the end of the tick, never mid-event. */
    public void close() {
        Screens.replaceLater(this, parent);
    }

    /**
     * Does not pause singleplayer: pausing makes the integrated server save the world every time the screen opens.
     * Over a screen that already pauses (Mod Menu in the pause menu) the game stays paused, because resuming here
     * would cause another save when going back to it.
     */
    @Override
    public boolean isPauseScreen() { return parent != null && parent.isPauseScreen(); }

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

    @Override
    public void onKeyReleased(int keyCode, char typedChar, UKeyboard.Modifiers modifiers) {
        MWComponent focused = root.getFocusManager().getFocused();
        if (focused != null) focused.keyReleased(keyCode);
        super.onKeyReleased(keyCode, typedChar, modifiers);
    }
}
