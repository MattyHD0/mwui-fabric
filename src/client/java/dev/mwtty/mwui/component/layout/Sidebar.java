package dev.mwtty.mwui.component.layout;

import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.core.RoundedBox;
import dev.mwtty.mwui.state.Observable;
import dev.mwtty.mwui.state.ViewState;
import dev.mwtty.mwui.theme.Colors;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/** Vertical navigation list (e.g. config categories); the selected entry is highlighted. */
public class Sidebar extends Stack {
    private final Observable<Integer> selected;
    private final List<Entry> entries = new ArrayList<>();

    public Sidebar(List<String> titles, int initial) {
        super(Direction.VERTICAL);
        gap(2f);
        selected = Observable.of(initial);
        for (int i = 0; i < titles.size(); i++) {
            Entry e = new Entry(i, titles.get(i));
            entries.add(e);
            add(e);
        }
        selected.onChange(i -> entries.forEach(e -> e.refresh(true)));
    }

    public Observable<Integer> selected() { return selected; }

    /**
     * Starts on the entry that was selected the last time, and keeps {@code state} up to date. Call it while building
     * the screen, before reading {@link #selected()}.
     */
    public Sidebar remember(ViewState state, String key) {
        int initial = selected.get();
        if (state.track(key, selected) && (selected.get() < 0 || selected.get() >= entries.size())) selected.set(initial);
        return this;
    }

    private final class Entry extends RoundedBox {
        private final int index;
        private final Label label;

        Entry(int index, String title) {
            this.index = index;
            setFocusable(true);
            radiusToken(Tokens.RADIUS_SM);
            hollowBorder(true); // the fill is see-through
            getConstraints().setWidth(new RelativeConstraint(1f));
            getConstraints().setHeight(new PixelConstraint(22f));
            label = new Label(title).color(t -> isOn() ? t.get(Tokens.TEXT) : isHovering() ? t.get(Tokens.TEXT) : t.get(Tokens.TEXT_MUTED));
            label.getConstraints().setX(new PixelConstraint(8f));
            label.getConstraints().setY(new gg.essential.elementa.constraints.CenterConstraint());
            content().addChild(label);
        }

        private boolean isOn() { return selected.get() == index; }

        @Override
        protected void clicked() { if (!isDisabled()) selected.set(index); }

        @Override
        protected Color resolveFill(Theme t) {
            if (isOn()) return Colors.alpha(t.get(Tokens.PRIMARY), 0.22f);
            return isHovering() ? t.get(Tokens.SURFACE_VARIANT) : Colors.transparent(t.get(Tokens.SURFACE_VARIANT));
        }

        @Override
        protected Color resolveBorder(Theme t) {
            return isFocused() ? t.get(Tokens.BORDER_FOCUS) : Colors.transparent(resolveFill(t));
        }

        @Override
        protected void restyle(Theme t, boolean animate) {
            super.restyle(t, animate);
            label.refresh(animate);
        }
    }
}
