package dev.mwtty.mwui.hud;

import dev.mwtty.mwui.core.ThemeRoot;
import dev.mwtty.mwui.theme.Theme;
import gg.essential.elementa.ElementaVersion;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.components.Window;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.renderer.ElementaExtractor;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * One element of a mod's HUD: any component, attached to a point of the screen. Created with {@link ModHud#add}.
 *
 * <p>The component is built the first time it is drawn or asked for, because Minecraft has no fonts yet while mods
 * initialize. It needs a size of its own (fixed, or taken from its children); a width relative to the parent
 * would be relative to the whole screen.
 */
public final class HudWidget {
    /** What the player changed; restored by the editor's undo. */
    record State(HudPlacement placement, boolean hidden) {}

    private final ModHud hud;
    private final String id;
    private final Supplier<? extends UIComponent> factory;
    private UIComponent content;
    private final HudPlacement defaults;
    private final Window window = new Window(ElementaVersion.V10);
    private final ThemeRoot root;

    private String title;
    private boolean movable = true;
    private boolean interactive;
    private BooleanSupplier visibleWhen = () -> true;

    private HudPlacement custom;
    private boolean hidden;

    private boolean settled, failed, engaged;
    private float screenW = Float.NaN, screenH = Float.NaN, appliedScale = Float.NaN;
    private float appliedX = Float.NaN, appliedY = Float.NaN;
    private float left, top, width, height;

    HudWidget(ModHud hud, String id, HudPlacement defaults, Supplier<? extends UIComponent> factory, Theme theme) {
        this.hud = hud;
        this.id = Objects.requireNonNull(id, "id");
        this.defaults = defaults;
        this.factory = Objects.requireNonNull(factory, "content");
        title = dev.mwtty.mwui.config.Option.humanize(id);
        root = new ThemeRoot(theme);
        root.getConstraints().setX(new PixelConstraint(0f));
        root.getConstraints().setY(new PixelConstraint(0f));
        window.addChild(root);
    }

    // ---- configuration (fluent) ----

    /** Name shown in the editor. Derived from the id by default ("health_bar" is "Health Bar"). */
    public HudWidget title(String title) { this.title = title; return this; }

    /**
     * Whether it reacts to the mouse while the cursor is free (by default, with the chat open: see
     * {@link ModHud#interactiveOver}). Off by default. The keyboard always stays with the open screen.
     */
    public HudWidget interactive(boolean interactive) { this.interactive = interactive; return this; }

    /** Whether the player can move, resize and hide it in the editor. On by default. */
    public HudWidget movable(boolean movable) { this.movable = movable; return this; }

    /** Checked every frame. The editor shows the element regardless, so that it can be placed. */
    public HudWidget visibleWhen(BooleanSupplier condition) { visibleWhen = Objects.requireNonNull(condition); return this; }

    // ---- state ----

    public ModHud hud() { return hud; }

    public String id() { return id; }

    public String title() { return title; }

    /** The component, built now if it was not yet. Not from a mod initializer: it is too early for text. */
    public UIComponent content() {
        if (content == null) {
            content = Objects.requireNonNull(factory.get(), "content");
            root.addChild(content);
        }
        return content;
    }

    public boolean isInteractive() { return interactive; }

    public boolean isMovable() { return movable; }

    /** Current placement: the player's if they moved it, otherwise the mod's. */
    public HudPlacement placement() { return custom != null ? custom : defaults; }

    /** Moves it as if the player had. Call {@link ModHud#saveLayout()} to keep it. */
    public void place(HudPlacement placement) {
        custom = Objects.requireNonNull(placement).equals(defaults) ? null : placement;
        store();
    }

    /** Whether the player hid it. */
    public boolean isHidden() { return hidden; }

    public void setHidden(boolean hidden) {
        this.hidden = hidden;
        store();
    }

    /** Back to where the mod put it, and visible. */
    public void resetLayout() { restore(new State(null, false)); }

    /** Screen position and size in GUI pixels, scale included, as last drawn. */
    public float left() { return left; }

    public float top() { return top; }

    public float width() { return width; }

    public float height() { return height; }

    /** True once a component of this element threw while drawing. It is no longer drawn; the rest of the HUD is. */
    public boolean hasFailed() { return failed; }

    // ---- internals ----

    ThemeRoot root() { return root; }

    /** Where its current placement puts it, which is only drawn in the next frame. */
    HudGroup.Box box(float screenWidth, float screenHeight) {
        HudPlacement p = placement();
        float w = content().getWidth() * p.scale(), h = content().getHeight() * p.scale();
        return new HudGroup.Box(p.left(screenWidth, w), p.top(screenHeight, h), w, h, p.scale());
    }

    State state() { return new State(custom, hidden); }

    void restore(State s) {
        custom = s.placement();
        hidden = s.hidden();
        store();
    }

    private void store() { hud.layout().put(id, new HudLayoutFile.Entry(custom, hidden)); }

    void load(HudLayoutFile.Entry saved) {
        if (!movable) return;
        custom = saved.placement();
        hidden = saved.hidden();
    }

    boolean shown(boolean editing) {
        if (failed) return false;
        if (editing) return movable ? !hidden || hud.showsHidden() : visible();
        return !(hidden && movable) && visible();
    }

    private boolean visible() {
        try {
            return visibleWhen.getAsBoolean();
        } catch (RuntimeException e) {
            fail(e);
            return false;
        }
    }

    boolean contains(double x, double y) { return x >= left && x < left + width && y >= top && y < top + height; }

    /** Runs one frame of the components and puts them in place. @param pointer whether they can see the mouse */
    void prepare(int screenWidth, int screenHeight, float rootHeight, boolean pointer) {
        try {
            content();
        } catch (RuntimeException e) {
            fail(e);
            return;
        }
        float scale = placement().scale();
        if (screenWidth != screenW || rootHeight != screenH || scale != appliedScale) {
            screenW = screenWidth;
            screenH = rootHeight;
            appliedScale = scale;
            appliedX = appliedY = Float.NaN;
            root.getConstraints().setWidth(new PixelConstraint(screenWidth / scale));
            root.getConstraints().setHeight(new PixelConstraint(rootHeight / scale));
            window.onWindowResize();
        }
        if (!settled) { // sizes that depend on the theme are only known after a frame or two; do not show that
            settled = true;
            for (int i = 0; i < 3; i++) frame(scale, false);
        }
        frame(scale, pointer);
        if (failed) return;

        width = content.getWidth() * scale;
        height = content.getHeight() * scale;
        float pixel = 1f / (float) gg.essential.universal.UResolution.getScaleFactor();
        left = Math.round(placement().left(screenWidth, width) / pixel) * pixel;
        top = Math.round(placement().top(screenHeight, height) / pixel) * pixel;
        float x = left / scale, y = top / scale;
        if (x != appliedX || y != appliedY) {
            appliedX = x;
            appliedY = y;
            content.getConstraints().setX(new PixelConstraint(x));
            content.getConstraints().setY(new PixelConstraint(y));
            window.invalidateCachedConstraints();
        }
    }

    private void frame(float scale, boolean pointer) {
        if (pointer) HudPointer.scaled(scale, window::prepareFrame);
        else HudPointer.away(window::prepareFrame);
        // Elementa catches the exception and prints it; a window that failed never draws again
        if (window.getHasErrored() && !failed) fail(null);
    }

    void extract(ElementaExtractor target, float guiScale) {
        window.extract(new ScaledExtractor(target, guiScale, placement().scale()));
    }

    /** Items and anything else only Minecraft can draw goes on top of the components. */
    void extractVanilla(GuiGraphicsExtractor graphics) {
        graphics.pose().pushMatrix();
        try {
            graphics.pose().scale(placement().scale());
            VanillaElement.extractTree(content, graphics);
        } finally {
            graphics.pose().popMatrix();
        }
    }

    void fail(Throwable cause) {
        failed = true;
        ModHud.LOG.error("HUD element '{}' of {} failed and is no longer shown", id, hud.modId(), cause);
    }

    // ---- mouse ----

    void click(int button) {
        engaged = true;
        HudPointer.scaled(placement().scale(), () ->
            window.mouseClick(gg.essential.universal.UMouse.Scaled.getX(), gg.essential.universal.UMouse.Scaled.getY(), button));
    }

    void release() {
        HudPointer.scaled(placement().scale(), window::mouseRelease);
        // there is no keyboard here, so a focus ring would only be left behind
        if (!root.hasOpenOverlay()) root.getFocusManager().clear();
    }

    void scroll(double amount) { HudPointer.scaled(placement().scale(), () -> window.mouseScroll(amount)); }

    /** The cursor is gone: lets go of whatever was pressed or open. */
    void disengage() {
        if (!engaged) return;
        engaged = false;
        HudPointer.away(window::mouseRelease);
        for (int i = 0; i < 16 && root.closeTopOverlay(); i++) { } // bounded: a closer may refuse
        root.getFocusManager().clear();
    }
}
