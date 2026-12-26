package dev.mwtty.mwui.component.layout;

import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.core.Animator;
import dev.mwtty.mwui.core.Deferred;
import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.state.Observable;
import dev.mwtty.mwui.state.ViewState;
import dev.mwtty.mwui.theme.Colors;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.components.UIBlock;
import gg.essential.elementa.components.UIContainer;
import gg.essential.elementa.constraints.AdditiveConstraint;
import gg.essential.elementa.constraints.CenterConstraint;
import gg.essential.elementa.constraints.ChildBasedSizeConstraint;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/** Tab strip with an underline on the active tab; only the active tab's content is mounted. */
public class Tabs extends Stack {
    private final Stack strip = Stack.horizontal().gap(0f);
    private final UIContainer holder = new UIContainer();
    private final List<Header> headers = new ArrayList<>();
    private final List<UIComponent> pages = new ArrayList<>();
    private final Observable<Integer> selected = Observable.of(0);
    private UIComponent shown;

    public Tabs() {
        super(Direction.VERTICAL);
        gap(0f);
        UIContainer spacer = new UIContainer();
        spacer.getConstraints().setWidth(new PixelConstraint(1f));
        spacer.getConstraints().setHeight(new PixelConstraint(8f));
        holder.getConstraints().setWidth(new RelativeConstraint(1f));
        holder.getConstraints().setHeight(new ChildBasedSizeConstraint());
        add(strip, new Divider(), spacer, holder);
        selected.onChange(i -> {
            headers.forEach(h -> h.refresh(true));
            mount(i);
        });
    }

    public Tabs addTab(String title, UIComponent content) {
        Header h = new Header(headers.size(), title);
        headers.add(h);
        pages.add(content);
        strip.add(h);
        if (pages.size() == 1) mount(0);
        return this;
    }

    public Observable<Integer> selected() { return selected; }

    /** The content of every tab, including the ones that are not shown. */
    public List<UIComponent> pages() { return List.copyOf(pages); }

    /**
     * Opens on the tab it was left on the last time, and keeps {@code state} up to date. Call it after adding the
     * tabs, while building the screen.
     */
    public Tabs remember(ViewState state, String key) {
        int initial = selected.get();
        if (!state.track(key, selected)) return this;
        if (selected.get() < 0 || selected.get() >= pages.size()) selected.set(initial); // that tab is gone
        swap(pages.isEmpty() ? null : pages.get(selected.get())); // now, so that the other tab is not drawn first
        return this;
    }

    private void mount(int index) {
        UIComponent next = index >= 0 && index < pages.size() ? pages.get(index) : null;
        // Swapping children mid-event is unsafe in Elementa; do it at the end of the tick.
        Deferred.later(() -> swap(next));
        if (shown == null && next != null) { // first page: nothing is iterating yet
            shown = next;
            holder.addChild(next);
        }
    }

    private void swap(UIComponent next) {
        if (shown == next) return;
        if (shown != null) holder.removeChild(shown);
        shown = next;
        if (next != null) holder.addChild(next);
    }

    private final class Header extends MWComponent {
        final int index;
        final Label label;
        final UIBlock underline = new UIBlock(new Color(0, 0, 0, 0));
        private float appliedWidth = Float.NaN;

        Header(int index, String title) {
            this.index = index;
            setFocusable(true);
            getConstraints().setHeight(new PixelConstraint(24f));
            label = new Label(title).color(t -> selected.get() == index || isHovering()
                ? t.get(Tokens.TEXT) : t.get(Tokens.TEXT_MUTED));
            label.getConstraints().setX(new CenterConstraint());
            label.getConstraints().setY(new CenterConstraint());
            addChild(label);
            underline.getConstraints().setX(new PixelConstraint(0f));
            underline.getConstraints().setY(new AdditiveConstraint(new RelativeConstraint(1f), new PixelConstraint(-2f)));
            underline.getConstraints().setWidth(new RelativeConstraint(1f));
            underline.getConstraints().setHeight(new PixelConstraint(2f));
            addChild(underline);
        }

        @Override
        protected void clicked() { if (!isDisabled()) selected.set(index); }

        @Override
        protected void onFrame() {
            float w = label.getWidth() + 2f * theme().get(Tokens.SPACING_LG);
            if (w == appliedWidth) return;
            appliedWidth = w;
            getConstraints().setWidth(new PixelConstraint(w));
        }

        @Override
        protected void restyle(Theme t, boolean animate) {
            label.refresh(animate);
            Color c = isFocused() ? t.get(Tokens.BORDER_FOCUS)
                : selected.get() == index ? t.get(Tokens.PRIMARY)
                : Colors.transparent(t.get(Tokens.PRIMARY));
            Animator.color(underline, c, t, animate);
        }
    }
}
