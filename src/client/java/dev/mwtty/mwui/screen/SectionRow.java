package dev.mwtty.mwui.screen;

import dev.mwtty.mwui.component.display.Icon;
import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.component.display.Paragraph;
import dev.mwtty.mwui.component.layout.Collapsible;
import dev.mwtty.mwui.component.layout.Stack;
import dev.mwtty.mwui.config.ConfigSection;
import dev.mwtty.mwui.core.RoundedBox;
import dev.mwtty.mwui.core.Sizes;
import dev.mwtty.mwui.state.Observable;
import dev.mwtty.mwui.theme.Colors;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.constraints.CenterConstraint;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;

/** A section of a config screen: a header like a {@link SettingRow}, with an arrow, and the rows of its options below. */
class SectionRow extends Collapsible {
    SectionRow(ConfigSection section) {
        super(open -> new Header(section, open), false);
        gap(8f); // the same as between the rows
    }

    private static final class Header extends RoundedBox {
        private static final float PAD = 10f, ARROW = 8f, MIN_HEIGHT = 40f;

        private final Observable<Boolean> open;
        private final Stack text = Stack.vertical().gap(3f);
        private final Icon arrow = new Icon(Icon.Glyph.CHEVRON_DOWN, ARROW).color(Tokens.TEXT_MUTED);
        private float appliedHeight = MIN_HEIGHT;

        Header(ConfigSection section, Observable<Boolean> open) {
            this.open = open;
            setFocusable(true);
            radiusToken(Tokens.RADIUS_LG);
            fill(t -> isHovering() ? Colors.mix(t.get(Tokens.SURFACE), t.get(Tokens.TEXT), 0.06f) : t.get(Tokens.SURFACE));
            border(t -> t.get(isFocused() ? Tokens.BORDER_FOCUS : Tokens.BORDER));
            getConstraints().setWidth(new RelativeConstraint(1f));
            getConstraints().setHeight(new PixelConstraint(MIN_HEIGHT));

            text.add(new Label(section.name()));
            if (!section.description().isEmpty()) text.add(new Paragraph(section.description()).color(Tokens.TEXT_MUTED));
            text.getConstraints().setX(new PixelConstraint(PAD));
            text.getConstraints().setY(new CenterConstraint());
            text.getConstraints().setWidth(Sizes.relativeMinus(PAD * 3 + ARROW));
            content().addChild(text);

            arrow.getConstraints().setX(new PixelConstraint(PAD, true, false));
            arrow.getConstraints().setY(new CenterConstraint());
            content().addChild(arrow);
        }

        @Override
        protected void clicked() { open.set(!open.get()); }

        @Override
        protected void restyle(Theme t, boolean animate) {
            super.restyle(t, animate);
            arrow.glyph(open.get() ? Icon.Glyph.CHEVRON_UP : Icon.Glyph.CHEVRON_DOWN);
            arrow.refresh(animate);
        }

        @Override
        protected void onFrame() {
            super.onFrame();
            float height = Math.max(MIN_HEIGHT, text.getHeight() + 2f * PAD);
            if (height == appliedHeight) return;
            appliedHeight = height;
            getConstraints().setHeight(new PixelConstraint(height));
        }
    }
}
