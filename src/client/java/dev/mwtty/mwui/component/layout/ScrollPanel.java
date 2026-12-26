package dev.mwtty.mwui.component.layout;

import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.core.RoundedBox;
import dev.mwtty.mwui.state.Observable;
import dev.mwtty.mwui.state.ViewState;
import dev.mwtty.mwui.theme.Colors;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.components.ScrollComponent;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;
import gg.essential.elementa.dsl.BasicConstraintsKt;
import kotlin.Unit;

/** Vertical scroll area with a themed, rounded scrollbar (hidden when there is nothing to scroll). */
public class ScrollPanel extends MWComponent {
    private final ScrollComponent scroll;
    private static final float BAR_INSET = 3f;
    /** Layout passes that {@link #scrollTo} is repeated for, while content that was just added gets its final height. */
    private static final int SETTLE_PASSES = 10;
    private final float innerPadding;
    private float target;
    private int settling;
    /** Null until {@link #remember} is called. */
    private Observable<Float> remembered;
    private final RoundedBox thumb = new RoundedBox();
    /** Hover and pressed state live on the hit area, so the visible thumb is restyled whenever it changes. */
    private final RoundedBox bar = new RoundedBox() {
        @Override
        protected void restyle(Theme t, boolean animate) {
            super.restyle(t, animate);
            thumb.refresh(animate);
        }

        /** Elementa places the bar with scroll offset / content height, which is NaN while the content is 0 px tall and would crash the draw. */
        @Override
        public float getTop() {
            float top = super.getTop();
            return Float.isNaN(top) ? ScrollPanel.this.getTop() : top;
        }
    };

    /** Page scroll area: 8 px of padding keeps the first and last items off the edges. */
    public ScrollPanel() { this(8f); }

    /** {@code innerPadding} is added before the first and after the last item; use 0 for compact lists such as dropdown menus. */
    public ScrollPanel(float innerPadding) {
        this.innerPadding = innerPadding;
        scroll = new ScrollComponent("", innerPadding);
        scroll.getConstraints().setX(new PixelConstraint(0f));
        scroll.getConstraints().setY(new PixelConstraint(0f));
        scroll.getConstraints().setWidth(new RelativeConstraint(1f));
        scroll.getConstraints().setHeight(new RelativeConstraint(1f));
        addChild(scroll);

        // The bar Elementa drives is an invisible full-height hit area; the thumb you see is inset inside it,
        // so it never touches the top or bottom edge of the scroll area.
        bar.radiusToken(Tokens.RADIUS_FULL)
            .fill(t -> Colors.transparent(t.get(Tokens.TEXT_MUTED)))
            .border(t -> Colors.transparent(t.get(Tokens.TEXT_MUTED)));
        thumb.radiusToken(Tokens.RADIUS_FULL)
            .fill(t -> Colors.alpha(t.get(Tokens.TEXT_MUTED), bar.isHovering() || bar.isPressed() ? 0.8f : 0.45f))
            .border(t -> Colors.alpha(t.get(Tokens.TEXT_MUTED), bar.isHovering() || bar.isPressed() ? 0.8f : 0.45f));
        thumb.getConstraints().setX(new PixelConstraint(0f));
        thumb.getConstraints().setY(new PixelConstraint(BAR_INSET));
        thumb.getConstraints().setWidth(new RelativeConstraint(1f));
        thumb.getConstraints().setHeight(dev.mwtty.mwui.core.Sizes.relativeMinus(2f * BAR_INSET));
        bar.content().addChild(thumb);
        bar.getConstraints().setX(new PixelConstraint(2f, true, false));
        bar.getConstraints().setWidth(new PixelConstraint(5f));
        addChild(bar);
        scroll.setVerticalScrollBarComponent(bar, true);
        // Elementa slides the bar to its new place; after a jump it has to be there from the first frame
        scroll.addScrollAdjustEvent(false, (scrolled, visible) -> {
            if (settling > 0) bar.getConstraints().setY(BasicConstraintsKt.basicYConstraint(
                b -> b.getParent().getTop() + (b.getParent().getHeight() - b.getHeight()) * scrolled));
            return Unit.INSTANCE;
        });
    }

    /** Adds content. Give it a width of about {@code RelativeConstraint(1) - 10px} to leave room for the scrollbar. */
    public ScrollPanel add(UIComponent... children) {
        for (UIComponent c : children) scroll.addChild(c);
        return this;
    }

    public ScrollComponent scroll() { return scroll; }

    /** How far down it is scrolled, in pixels: 0 at the top. */
    public float position() { return settling > 0 ? target : Math.max(0f, innerPadding - scroll.getVerticalOffset()); }

    /**
     * Jumps to a {@link #position()}, or to the end if the content is shorter than that. Works for content added just
     * now, or before the panel is first drawn.
     */
    public void scrollTo(float position) {
        target = Math.max(0f, position);
        settling = SETTLE_PASSES;
    }

    /** Opens scrolled to where it was left the last time, and keeps {@code state} up to date. */
    public ScrollPanel remember(ViewState state, String key) {
        remembered = Observable.of(0f);
        if (state.track(key, remembered)) scrollTo(remembered.get());
        return this;
    }

    @Override
    protected void onFrame() {
        if (remembered != null) remembered.set(position());
        if (settling == 0) return;
        settling--;
        scroll.scrollTo(scroll.getHorizontalOffset(), innerPadding - target, false);
    }

    @Override
    protected void restyle(Theme t, boolean animate) {
        bar.refresh(animate);
        thumb.refresh(animate);
    }
}
