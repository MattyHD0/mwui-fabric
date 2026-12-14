package dev.mwtty.mwui.component.input;

import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.core.Sizes;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.constraints.CenterConstraint;
import gg.essential.elementa.constraints.PixelConstraint;

/** A {@link TextInput} for filtering: placeholder "Search..." and a small x that clears it. */
public class SearchBar extends TextInput {
    private final Clear clear = new Clear();
    private boolean shown;

    public SearchBar() {
        super("Search...");
        input().getConstraints().setWidth(Sizes.relativeMinus(12f + 18f));
        clear.getConstraints().setX(new PixelConstraint(4f, true, false));
        clear.getConstraints().setY(new CenterConstraint());
        value().onChange(s -> toggle(!s.isEmpty()));
    }

    private void toggle(boolean show) {
        if (show == shown) return;
        shown = show;
        dev.mwtty.mwui.core.Deferred.later(() -> {
            if (shown && !clear.getHasParent()) content().addChild(clear);
            else if (!shown && clear.getHasParent()) content().removeChild(clear);
        });
    }

    private final class Clear extends MWComponent {
        private final Label x = new Label("x").color(t -> isHovering() ? t.get(Tokens.TEXT) : t.get(Tokens.TEXT_MUTED));

        Clear() {
            getConstraints().setWidth(new PixelConstraint(14f));
            getConstraints().setHeight(new PixelConstraint(14f));
            x.getConstraints().setX(new CenterConstraint());
            x.getConstraints().setY(new CenterConstraint());
            addChild(x);
        }

        @Override
        protected void clicked() { setText(""); }

        @Override
        protected void restyle(Theme t, boolean animate) { x.refresh(animate); }
    }
}
