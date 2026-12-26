package dev.mwtty.mwui.component.layout;

import dev.mwtty.mwui.component.display.Icon;
import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.core.Deferred;
import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.core.Sizes;
import dev.mwtty.mwui.state.Observable;
import dev.mwtty.mwui.state.ViewState;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.constraints.CenterConstraint;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;

import java.util.function.Function;

/** Header that shows or hides a body when clicked (accordion section). */
public class Collapsible extends Stack {
    private final Observable<Boolean> open;
    private final MWComponent header;
    private final Stack body = Stack.vertical().gap(8f);
    private boolean mounted;

    public Collapsible(String title, boolean initiallyOpen) { this(open -> new Header(title, open), initiallyOpen); }

    /**
     * With a header of your own: {@code header} gets whether the section is open and makes a component that changes it
     * when clicked. It is restyled every time the section opens or closes.
     */
    public Collapsible(Function<Observable<Boolean>, MWComponent> header, boolean initiallyOpen) {
        super(Direction.VERTICAL);
        gap(4f);
        open = Observable.of(initiallyOpen);
        this.header = header.apply(open);
        body.getConstraints().setX(new PixelConstraint(14f));
        body.getConstraints().setWidth(Sizes.relativeMinus(14f));
        add(this.header);
        sync();
        open.onChange(o -> {
            this.header.refresh(true);
            Deferred.later(this::sync);
        });
    }

    /** Adds content to the collapsible body. */
    public Collapsible content(UIComponent... children) {
        body.add(children);
        return this;
    }

    public Observable<Boolean> open() { return open; }

    /** What the section shows when it is open. */
    public Stack body() { return body; }

    /** Opens as it was left the last time, and keeps {@code state} up to date. Call it while building the screen. */
    public Collapsible remember(ViewState state, String key) {
        if (state.track(key, open)) sync(); // now, so that it is not drawn closed first
        return this;
    }

    private void sync() {
        boolean want = open.get();
        if (want == mounted) return;
        if (want) add(body); else removeChild(body);
        mounted = want;
    }

    private static final class Header extends MWComponent {
        final Icon chevron = new Icon(Icon.Glyph.CHEVRON_RIGHT).color(Tokens.TEXT_MUTED);
        final Label title;
        final Observable<Boolean> open;

        Header(String text, Observable<Boolean> open) {
            this.open = open;
            setFocusable(true);
            getConstraints().setWidth(new RelativeConstraint(1f));
            getConstraints().setHeight(new PixelConstraint(20f));
            chevron.getConstraints().setX(new PixelConstraint(2f));
            chevron.besideText();
            addChild(chevron);
            title = new Label(text).color(t -> isFocused() ? t.get(Tokens.BORDER_FOCUS)
                : isHovering() ? t.get(Tokens.TEXT) : t.get(Tokens.TEXT_MUTED));
            title.getConstraints().setX(new PixelConstraint(14f));
            title.getConstraints().setY(new CenterConstraint());
            addChild(title);
        }

        @Override
        protected void clicked() { if (!isDisabled()) open.set(!open.get()); }

        @Override
        protected void restyle(Theme t, boolean animate) {
            chevron.glyph(open.get() ? Icon.Glyph.CHEVRON_DOWN : Icon.Glyph.CHEVRON_RIGHT);
            chevron.refresh(animate);
            title.refresh(animate);
        }
    }
}
