package dev.mwtty.mwui.component.feedback;

import dev.mwtty.mwui.component.layout.Panel;
import dev.mwtty.mwui.core.Animator;
import dev.mwtty.mwui.core.Deferred;
import dev.mwtty.mwui.core.FocusManager;
import dev.mwtty.mwui.core.Overlays;
import dev.mwtty.mwui.core.ThemeRoot;
import dev.mwtty.mwui.theme.Colors;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.components.UIBlock;
import gg.essential.elementa.components.Window;
import gg.essential.elementa.constraints.ConstantColorConstraint;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;

import java.awt.Color;

/**
 * A {@link Panel} that floats above everything else: it is attached to the nearest {@link ThemeRoot}
 * (so it inherits the theme and is never clipped by scroll areas) and positioned relative to an anchor,
 * the screen centre or fixed coordinates. Base of Popover, Tooltip, Modal and Toast.
 */
public class OverlayBox extends Panel {
    public enum Placement { BELOW, ABOVE, CENTER, MANUAL }

    /** NONE: nothing behind. TRANSPARENT: invisible click catcher. DIM: the theme's overlay colour. */
    public enum Scrim { NONE, TRANSPARENT, DIM }

    /** Click catcher / dim layer; once the overlay starts closing it stops reacting to the mouse while it fades out. */
    private final UIBlock scrim = new UIBlock(new Color(0, 0, 0, 0)) {
        @Override
        public boolean isPointInside(float x, float y) {
            return open && super.isPointInside(x, y);
        }
    };
    private final Runnable closer = this::close;
    private Placement placement = Placement.BELOW;
    private Scrim scrimMode = Scrim.TRANSPARENT;
    private boolean dismissOnScrim = true;
    private boolean matchAnchorWidth;
    private boolean closeWithAnchor;
    private float gap = 4f;
    private float manualX, manualY;
    private Runnable onClose = () -> {};
    private Runnable onShow = () -> {};
    private boolean escCloses = true;

    private ThemeRoot host;
    private UIComponent anchor;
    private boolean open, attached;
    private long shownAt, hiddenAt;
    private boolean exiting;
    private float fade = 1f;
    private boolean slideIn = true;
    private boolean slideFromBelow;
    private float slidePx = 6f;
    private float appliedX = Float.NaN, appliedY = Float.NaN, appliedW = Float.NaN;

    public OverlayBox() {
        shadow(true);
        scrim.getConstraints().setX(new PixelConstraint(0f));
        scrim.getConstraints().setY(new PixelConstraint(0f));
        scrim.getConstraints().setWidth(new RelativeConstraint(1f));
        scrim.getConstraints().setHeight(new RelativeConstraint(1f));
        scrim.onMouseClickConsumer(e -> {
            if (open && dismissOnScrim) close();
        });
    }

    // ---- configuration ----

    public OverlayBox placement(Placement placement) { this.placement = placement; return this; }

    public OverlayBox scrim(Scrim mode) { this.scrimMode = mode; return this; }

    public OverlayBox dismissOnScrimClick(boolean dismiss) { this.dismissOnScrim = dismiss; return this; }

    /** BELOW/ABOVE only: the box is as wide as its anchor. */
    public OverlayBox matchAnchorWidth(boolean match) { this.matchAnchorWidth = match; return this; }

    /**
     * Closes the overlay when its anchor (or anything above it) is removed from the screen. Always the case for
     * BELOW/ABOVE, which cannot be placed without the anchor; off by default for the others.
     */
    public OverlayBox closeWithAnchor(boolean close) { this.closeWithAnchor = close; return this; }

    public OverlayBox gap(float gap) { this.gap = gap; return this; }

    public OverlayBox onClose(Runnable action) { this.onClose = action; return this; }

    /** MANUAL placement: position in pixels from the host's top-left. */
    public OverlayBox moveTo(float x, float y) {
        manualX = x;
        manualY = y;
        return this;
    }

    public boolean isOpen() { return open; }

    /** A closing overlay is only a picture: clicks go through it to whatever is underneath. */
    @Override
    public boolean isPointInside(float x, float y) {
        return !exiting && super.isPointInside(x, y);
    }

    // ---- lifecycle ----

    /**
     * Opens the overlay. {@code owner} is the anchor and decides which ThemeRoot hosts it. The components
     * are attached at the end of the tick: show() is usually called from a click or frame callback, and
     * Elementa forbids changing the host's children while it iterates over them.
     */
    public void show(UIComponent owner) {
        ThemeRoot next = Overlays.host(owner);
        if (open && next == host) return;
        host = next;
        anchor = owner;
        open = true;
        exiting = false;
        if (escCloses) host.pushOverlay(closer);
        Deferred.later(() -> {
            if (!open || host != next) return;
            if (anchorLost()) { // removed between show() and now
                close();
                return;
            }
            if (!attached) attach();
            appliedX = appliedY = appliedW = Float.NaN;
            shownAt = System.nanoTime();
            fade = slideIn ? 0f : 1f;
            reposition();
            if (scrimMode == Scrim.DIM) scrim.getConstraints().setColor(new ConstantColorConstraint(new Color(0, 0, 0, 0)));
            refresh(true); // fades the dim scrim in
            onShow.run();
        });
    }

    /** Whether Esc closes this overlay. Off for passive ones (tooltips, toasts) so Esc still reaches the screen. */
    public OverlayBox closeOnEscape(boolean close) { this.escCloses = close; return this; }

    /** Whether the overlay slides a few pixels into place when it opens (on by default). */
    public OverlayBox slideIn(boolean slide) { this.slideIn = slide; return this; }

    /** Where the entry slide starts: below the final position (rising into place) instead of above it, with the given distance. */
    public OverlayBox slideFromBelow(boolean fromBelow, float px) {
        this.slideFromBelow = fromBelow;
        this.slidePx = px;
        return this;
    }

    /** Runs once the overlay is actually attached and on screen (e.g. to focus a field inside it). */
    public OverlayBox onShow(Runnable action) { this.onShow = action; return this; }

    /**
     * Closes the overlay. The components are detached at the end of the tick (never mid-event); until then
     * it can still be drawn for a frame, and show() before that simply reuses it.
     */
    public void close() {
        if (!open) return;
        open = false;
        host.removeOverlay(closer);
        if (slideIn && attached) {
            exiting = true; // onFrame fades it out, then detaches
            hiddenAt = System.nanoTime();
        } else {
            Deferred.later(() -> {
                if (!open) detach();
            });
        }
        onClose.run();
    }

    private void attach() {
        if (scrimMode != Scrim.NONE) host.addChild(scrim);
        host.addChild(this);
        if (scrimMode != Scrim.NONE) scrim.setFloating(true);
        setFloating(true);
        attached = true;
    }

    private void detach() {
        if (!attached) return;
        attached = false;
        unfloat(this);
        host.removeChild(this);
        if (scrimMode != Scrim.NONE) {
            unfloat(scrim);
            host.removeChild(scrim);
        }
    }

    /**
     * Removes {@code c} from the Window's floating list. Do not guard this with isFloating(): that flag is
     * not the one setFloating() sets, and skipping the call leaves an invisible floating component that
     * keeps swallowing clicks. Elementa throws if the component is no longer inside a Window; in that
     * case there is no list left to clean.
     */
    private static void unfloat(UIComponent c) {
        try {
            c.setFloating(false);
        } catch (IllegalStateException ignored) {
            // screen already closed
        }
    }

    /**
     * True when this overlay depends on an anchor that is no longer on screen. Its position must not be read then:
     * Elementa keeps the parent of a removed component, so the lookup of its siblings fails and takes the game down.
     */
    private boolean anchorLost() {
        boolean needsAnchor = closeWithAnchor || matchAnchorWidth || placement == Placement.BELOW || placement == Placement.ABOVE;
        return needsAnchor && !isOnScreen(anchor);
    }

    /** Whether {@code c} is reachable from its Window. Checks the children lists, as getParent() outlives removal. */
    private static boolean isOnScreen(UIComponent c) {
        while (!(c instanceof Window)) {
            if (!c.getHasParent()) return false;
            UIComponent parent = c.getParent();
            if (parent == c || !parent.getChildren().contains(c)) return false;
            c = parent;
        }
        return true;
    }

    /** The anchor went away with the overlay open: nothing inside may keep the keyboard. */
    private void closeOrphan() {
        FocusManager focus = host.getFocusManager();
        if (focus.getFocused() != null && ownerOf(focus.getFocused()) == this) focus.clear();
        close();
    }

    // ---- layout ----

    private void reposition() {
        float w = matchAnchorWidth && anchor != null ? anchor.getWidth() : getWidth();
        float h = getHeight();
        float hostW = host.getWidth(), hostH = host.getHeight();
        float x, y;
        switch (placement) {
            case CENTER -> {
                x = (hostW - w) / 2f;
                y = (hostH - h) / 2f;
            }
            case MANUAL -> {
                x = Math.max(0f, Math.min(manualX, hostW - w));
                // not enough room below the point: show above it instead
                y = manualY + h > hostH ? Math.max(0f, manualY - h - 22f) : manualY;
            }
            default -> {
                float left = anchor.getLeft() - host.getLeft();
                float top = anchor.getTop() - host.getTop();
                float bottom = anchor.getBottom() - host.getTop();
                float yBelow = bottom + gap;
                float yAbove = top - gap - h;
                boolean fitsBelow = yBelow + h <= hostH;
                boolean fitsAbove = yAbove >= 0f;
                if (placement == Placement.BELOW) y = (fitsBelow || !fitsAbove) ? yBelow : yAbove;
                else y = (fitsAbove || !fitsBelow) ? yAbove : yBelow;
                x = Math.max(0f, Math.min(left, hostW - w));
            }
        }
        y += entryOffset(progress());
        if (x != appliedX) {
            appliedX = x;
            getConstraints().setX(new PixelConstraint(x));
        }
        if (y != appliedY) {
            appliedY = y;
            getConstraints().setY(new PixelConstraint(y));
        }
        if (matchAnchorWidth && w != appliedW) {
            appliedW = w;
            getConstraints().setWidth(new PixelConstraint(w));
        }
    }

    private static final long SLIDE_NANOS = 140_000_000L, EXIT_NANOS = 110_000_000L;

    private static float ease(float p) {
        p = Math.max(0f, Math.min(1f, p));
        return 1f - (1f - p) * (1f - p) * (1f - p);
    }

    /** Opening: 0 -> 1 over 140 ms. Closing: 1 -> 0 over 110 ms. Without slideIn the overlay is simply there or gone. */
    private float progress() {
        if (!slideIn) return open ? 1f : 0f;
        if (exiting) return 1f - ease((System.nanoTime() - hiddenAt) / (float) EXIT_NANOS);
        if (shownAt == 0L) return 1f;
        return ease((System.nanoTime() - shownAt) / (float) SLIDE_NANOS);
    }

    /** Pixels still to travel: the box rests at 0 and starts (or ends) a few pixels away, in the slide direction. */
    private float entryOffset(float progress) {
        float dir = slideFromBelow || placement == Placement.ABOVE ? 1f : -1f;
        return dir * slidePx * (1f - progress);
    }

    /** Current opacity of this overlay (1 when fully shown). Anything inside it can use this to fade along. */
    public float fade() { return fade; }

    /** The overlay that contains {@code c}, or null. */
    public static OverlayBox ownerOf(gg.essential.elementa.UIComponent c) {
        for (gg.essential.elementa.UIComponent p = c; p != null; ) {
            if (p instanceof OverlayBox box) return box;
            if (!p.getHasParent()) break; // getParent() throws on a component that is not in a tree yet
            gg.essential.elementa.UIComponent next = p.getParent();
            if (next == p) break;
            p = next;
        }
        return null;
    }

    /** True while this overlay is fading in or out, i.e. while colours set on its contents must follow the fade. */
    public boolean isFading() { return exiting || fade < 1f; }

    /** Wraps a colour so that it follows this overlay's fade. */
    public gg.essential.elementa.constraints.ColorConstraint fadeWrap(gg.essential.elementa.constraints.ColorConstraint c) {
        return new dev.mwtty.mwui.core.FadedColor(c, this, () -> fade);
    }

    /** The fade of the overlay that contains {@code c}, or 1 when it is not inside one. */
    public static float fadeOf(gg.essential.elementa.UIComponent c) {
        for (gg.essential.elementa.UIComponent p = c; p != null; ) {
            if (p instanceof OverlayBox box) return box.fade;
            if (!p.getHasParent()) break; // getParent() throws on a component that is not in a tree yet
            gg.essential.elementa.UIComponent next = p.getParent();
            if (next == p) break;
            p = next;
        }
        return 1f;
    }

    private static java.lang.reflect.Method colorConstraintGetter;

    /** UIConstraints has two getColor() differing only by return type, which Java cannot pick between, so this goes through reflection. */
    private static gg.essential.elementa.constraints.ColorConstraint colorConstraint(gg.essential.elementa.UIComponent c) {
        try {
            if (colorConstraintGetter == null) {
                for (java.lang.reflect.Method m : gg.essential.elementa.UIConstraints.class.getMethods()) {
                    if (m.getName().equals("getColor") && m.getParameterCount() == 0
                        && gg.essential.elementa.constraints.ColorConstraint.class.isAssignableFrom(m.getReturnType())) {
                        colorConstraintGetter = m;
                    }
                }
            }
            return (gg.essential.elementa.constraints.ColorConstraint) colorConstraintGetter.invoke(c.getConstraints());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Every descendant's colour constraint is wrapped once so its alpha follows {@link #fade}. */
    private void fadeTree(gg.essential.elementa.UIComponent c) {
        gg.essential.elementa.constraints.ColorConstraint current = colorConstraint(c);
        if (!(current instanceof dev.mwtty.mwui.core.FadedColor f && f.owner() == this)) {
            c.getConstraints().setColor(new dev.mwtty.mwui.core.FadedColor(current, this, () -> fade));
        }
        for (gg.essential.elementa.UIComponent child : new java.util.ArrayList<>(c.getChildren())) fadeTree(child);
    }

    @Override
    protected void onFrame() {
        super.onFrame();
        if (host == null || !(open || exiting)) return;
        boolean orphan = anchorLost();
        if (orphan && open) closeOrphan();
        float p = progress();
        fade = p;
        if (slideIn && (p < 1f || exiting)) fadeTree(this);
        if (!orphan) reposition(); // otherwise it fades out where it was
        if (exiting && p <= 0f) {
            exiting = false;
            Deferred.later(() -> {
                if (!open) detach();
            });
        }
    }

    @Override
    protected void restyle(Theme t, boolean animate) {
        super.restyle(t, animate);
        if (scrimMode == Scrim.DIM && attached) {
            Color target = open ? t.get(Tokens.OVERLAY) : Colors.transparent(t.get(Tokens.OVERLAY));
            Animator.color(scrim, target, t, animate);
        }
    }
}
