package dev.mwtty.mwui.hud;

import dev.mwtty.mwui.component.feedback.Toast;
import dev.mwtty.mwui.component.feedback.Toasts;
import dev.mwtty.mwui.core.Deferred;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Themes;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.components.UIContainer;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.renderer.impl.ElementaExtractorImpl;
import gg.essential.elementa.renderer.impl.Rect;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * A mod's own HUD overlay. Every mod creates one from its client initializer and adds its components to it:
 * <pre>{@code
 * public static final ModHud HUD = ModHud.create("mymod");
 *
 * HUD.add("fps", HudAnchor.TOP_LEFT, 4, 4, () -> new HudPanel().add(new LiveText(() -> mc.getFps() + " fps")));
 * }</pre>
 * Overlays are independent: each has its own theme, visibility, layout file ({@code config/<modid>-hud.json}) and
 * editor, and an error in one does not affect the others.
 *
 * <p>By default it behaves like the vanilla HUD: hidden with F1, and visible behind the chat and other screens.
 */
public final class ModHud {
    static final Logger LOG = LoggerFactory.getLogger("mwui-hud");
    /** Bottom to top. */
    private static final List<ModHud> ALL = new CopyOnWriteArrayList<>();

    private final String modId;
    private final HudLayer layer;
    private final HudLayoutFile layout;
    private final List<HudWidget> widgets = new CopyOnWriteArrayList<>();
    private final HudWidget notices;
    private final HudRenderer renderer = new HudRenderer(), topRenderer = new HudRenderer();

    private Theme theme = Themes.DARK;
    private boolean enabled = true;
    private boolean whenGuiHidden;
    private boolean overDebugScreen = true;
    private Predicate<Screen> over = screen -> true;
    private Predicate<Screen> interactiveOver = screen -> screen instanceof ChatScreen;
    private BooleanSupplier visibleWhen = () -> true;
    private boolean failed;
    /** Editor preference, kept until the game closes. */
    private boolean showHidden = true;

    private ModHud(String modId, HudLayer layer) {
        this.modId = modId;
        this.layer = layer;
        layout = new HudLayoutFile(FabricLoader.getInstance().getConfigDir().resolve(modId + "-hud.json"));
        notices = new HudWidget(this, "notifications", new HudPlacement(HudAnchor.TOP_LEFT, 0f, 0f), () -> {
            UIContainer nothing = new UIContainer();
            nothing.getConstraints().setWidth(new PixelConstraint(0f));
            nothing.getConstraints().setHeight(new PixelConstraint(0f));
            return nothing;
        }, theme).movable(false);
    }

    /** The overlay of {@code modId}, under the chat. Call it once, from the client initializer. */
    public static ModHud create(String modId) { return create(modId, HudLayer.BELOW_CHAT); }

    public static ModHud create(String modId, HudLayer layer) {
        if (get(modId) != null) throw new IllegalStateException("The mod '" + modId + "' already has a HUD: keep the one create() returned");
        ModHud hud = new ModHud(modId, layer);
        Identifier id = Identifier.fromNamespaceAndPath(modId, "mwui_hud");
        switch (layer) {
            case BEHIND_VANILLA -> HudElementRegistry.addFirst(id, (g, delta) -> hud.drawInGame(g, false));
            case BELOW_CHAT -> HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id, (g, delta) -> hud.drawInGame(g, false));
            case ABOVE_VANILLA -> HudElementRegistry.addLast(id, (g, delta) -> hud.drawInGame(g, false));
        }
        // the sleep overlay is the one part of the vanilla HUD that F1 does not skip
        HudElementRegistry.attachElementAfter(VanillaHudElements.SLEEP, id.withSuffix("_hidden_gui"), (g, delta) -> hud.drawInGame(g, true));
        HudInput.init();
        int at = 0;
        while (at < ALL.size() && ALL.get(at).layer.compareTo(layer) <= 0) at++;
        ALL.add(at, hud);
        return hud;
    }

    /** The overlay of {@code modId}, or null if it has none. */
    public static ModHud get(String modId) {
        for (ModHud h : ALL) if (h.modId.equals(modId)) return h;
        return null;
    }

    static List<ModHud> all() { return ALL; }

    // ---- content ----

    /**
     * Adds an element. {@code id} identifies it in the player's saved layout, so keep it between versions.
     *
     * @param x distance to the anchor, towards the inside of the screen (from the centre: to the right)
     * @param y distance to the anchor, towards the inside of the screen (from the centre: down)
     * @param content builds the component. It runs once, when the element is first drawn, so it may be added from the
     *     mod initializer although Minecraft cannot create components at that point
     */
    public HudWidget add(String id, HudAnchor anchor, float x, float y, Supplier<? extends UIComponent> content) {
        return add(id, new HudPlacement(anchor, x, y), content);
    }

    public HudWidget add(String id, HudPlacement placement, Supplier<? extends UIComponent> content) {
        if (widget(id) != null) throw new IllegalArgumentException("The HUD of " + modId + " already has an element '" + id + "'");
        HudWidget w = new HudWidget(this, id, Objects.requireNonNull(placement, "placement"), content, theme);
        w.load(layout.get(id));
        widgets.add(w);
        return w;
    }

    /** Removes an element. Its saved position is kept in case it is added again. */
    public void remove(String id) {
        HudWidget w = widget(id);
        if (w == null) return;
        HudInput.forget(w);
        widgets.remove(w);
    }

    /** The element with that id, or null. */
    public HudWidget widget(String id) {
        for (HudWidget w : widgets) if (w.id().equals(id)) return w;
        return null;
    }

    /** All elements, bottom to top. */
    public List<HudWidget> widgets() { return List.copyOf(widgets); }

    /** Shows a notification in the bottom right corner for three seconds. Those of several mods do not overlap. */
    public void notify(String message, Toast.Type type) { notify(message, type, 3f); }

    public void notify(String message, Toast.Type type, float seconds) { Toasts.show(notices.content(), message, type, seconds); }

    // ---- configuration (fluent) ----

    public ModHud theme(Theme theme) {
        this.theme = Objects.requireNonNull(theme);
        for (HudWidget w : widgets) w.root().setTheme(theme);
        notices.root().setTheme(theme);
        return this;
    }

    /** Extra condition for the whole overlay, checked every frame. */
    public ModHud visibleWhen(BooleanSupplier condition) { visibleWhen = Objects.requireNonNull(condition); return this; }

    /** Which open screens it stays visible behind (default: all). It is always visible with no screen open. */
    public ModHud visibleOver(Predicate<Screen> screens) { over = Objects.requireNonNull(screens); return this; }

    /** Keep showing it when the player hides the HUD with F1. Off by default. */
    public ModHud visibleWhenGuiHidden(boolean visible) { whenGuiHidden = visible; return this; }

    /** Keep showing it while the F3 debug screen is open. On by default. */
    public ModHud visibleOverDebugScreen(boolean visible) { overDebugScreen = visible; return this; }

    /** On which screens the elements marked {@link HudWidget#interactive} react to the mouse (default: the chat). */
    public ModHud interactiveOver(Predicate<Screen> screens) { interactiveOver = Objects.requireNonNull(screens); return this; }

    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public boolean isEnabled() { return enabled; }

    // ---- layout ----

    public String modId() { return modId; }

    public Theme theme() { return theme; }

    /** Screen where the player moves, resizes and hides this mod's elements. */
    public Screen editor(Screen parent) { return new HudEditor(this, parent); }

    /** Opens the editor at the end of the tick, which makes it safe to call from commands and key bindings. */
    public void openEditor() {
        Deferred.later(() -> {
            Minecraft mc = Minecraft.getInstance();
            mc.setScreenAndShow(editor(null));
        });
    }

    /** Puts every element back where the mod had it. */
    public void resetLayout() { widgets.forEach(HudWidget::resetLayout); }

    /** Writes the player's changes to disk. The editor does it when it closes. */
    public void saveLayout() { layout.save(); }

    boolean showsHidden() { return showHidden; }

    void showHidden(boolean show) { showHidden = show; }

    HudLayoutFile layout() { return layout; }

    // ---- drawing ----

    boolean isInteractiveOver(Screen screen) { return screen != null && interactiveOver.test(screen); }

    /** Whether it is on screen while playing (so not counting the editor). */
    boolean isShown(Minecraft mc) {
        if (!enabled || failed) return false;
        if (mc.gui.hud.isHidden() && !whenGuiHidden) return false;
        if (!overDebugScreen && mc.gui.hud.getDebugOverlay().showDebugScreen()) return false;
        Screen screen = mc.gui.screen();
        if (screen instanceof HudEditor e && e.hud() == this) return false; // it draws the overlay itself
        return (screen == null || over.test(screen)) && visibleWhen.getAsBoolean();
    }

    private void drawInGame(GuiGraphicsExtractor graphics, boolean guiHidden) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.hud.isHidden() != guiHidden) return;
        try {
            if (isShown(mc)) draw(graphics, false);
            else HudInput.release(this);
        } catch (RuntimeException e) {
            fail(e);
        }
    }

    void draw(GuiGraphicsExtractor graphics, boolean editing) {
        List<HudWidget> shown = new ArrayList<>();
        for (HudWidget w : widgets) if (w.shown(editing)) shown.add(w);
        if (!editing && hasToasts()) shown.add(notices);
        if (shown.isEmpty()) return;

        int screenW = graphics.guiWidth(), screenH = graphics.guiHeight();
        for (HudWidget w : shown) {
            float rootH = w == notices ? screenH - toastsBelow() : screenH;
            w.prepare(screenW, screenH, rootH, !editing && HudInput.hasPointer(w));
        }
        shown.removeIf(HudWidget::hasFailed);
        // items go over the components, so open lists and notifications need a layer of their own to cover them
        List<HudWidget> top = new ArrayList<>(shown);
        top.removeIf(w -> w != notices && !w.root().hasOpenOverlay());
        shown.removeAll(top);
        drawLayer(graphics, shown, renderer);
        drawLayer(graphics, top, topRenderer);
    }

    private void drawLayer(GuiGraphicsExtractor graphics, List<HudWidget> shown, HudRenderer renderer) {
        if (shown.isEmpty()) return;
        int screenW = graphics.guiWidth(), screenH = graphics.guiHeight();
        float guiScale = (float) gg.essential.universal.UResolution.getScaleFactor();
        ElementaExtractorImpl extractor = new ElementaExtractorImpl(
            new Rect(0, 0, Math.round(screenW * guiScale), Math.round(screenH * guiScale)), guiScale);
        for (HudWidget w : shown) {
            try {
                w.extract(extractor, guiScale);
            } catch (RuntimeException e) {
                w.fail(e);
                return; // it may have left clipping behind; the next frame starts clean without it
            }
        }
        renderer.draw(graphics, extractor.finish());
        for (HudWidget w : shown) {
            try {
                w.extractVanilla(graphics);
            } catch (RuntimeException e) {
                w.fail(e);
            }
        }
    }

    private void fail(RuntimeException e) {
        failed = true;
        LOG.error("The HUD of {} failed and is no longer shown", modId, e);
    }

    // ---- notifications ----

    private boolean hasToasts() {
        for (UIComponent c : notices.root().getChildren()) if (c instanceof Toast) return true;
        return false;
    }

    /** Height taken by the notifications of the overlays before this one. */
    private float toastsBelow() {
        float below = 0f;
        for (ModHud h : ALL) {
            if (h == this) break;
            below += h.toastsHeight();
        }
        return below;
    }

    private float toastsHeight() {
        if (!hasToasts() || !isShown(Minecraft.getInstance())) return 0f;
        float bottom = notices.root().getHeight(), top = bottom;
        for (UIComponent c : notices.root().getChildren()) if (c instanceof Toast) top = Math.min(top, c.getTop());
        return Math.max(0f, bottom - top - 6f); // 12 px of margin below, 6 px of gap above
    }
}
