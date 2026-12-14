package dev.mwtty.mwui.component.toggle;

import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.component.layout.Stack;
import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.core.RoundedBox;
import dev.mwtty.mwui.state.Observable;
import dev.mwtty.mwui.theme.Colors;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.constraints.CenterConstraint;
import gg.essential.elementa.constraints.PixelConstraint;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/** Vertical list of radio buttons sharing one {@link Observable} value. */
public class RadioGroup<T> extends Stack {
    private static final float CIRCLE = 16f;
    private static final float DOT = 8f;

    private final Observable<T> value;
    private final List<Radio> radios = new ArrayList<>();

    public RadioGroup(List<T> items, T initial) { this(items, initial, String::valueOf); }

    public RadioGroup(List<T> items, T initial, Function<T, String> labeler) {
        super(Direction.VERTICAL);
        gap(6f);
        this.value = Observable.of(initial);
        for (T item : items) {
            Radio r = new Radio(item, labeler.apply(item));
            radios.add(r);
            add(r);
        }
        value.onChange(v -> radios.forEach(r -> r.refresh(true)));
    }

    public Observable<T> value() { return value; }

    private final class Radio extends MWComponent {
        final T item;
        final RoundedBox circle = new RoundedBox();
        final RoundedBox dot = new RoundedBox();
        final Label text;
        private float appliedWidth = Float.NaN;

        Radio(T item, String label) {
            this.item = item;
            setFocusable(true);
            getConstraints().setHeight(new PixelConstraint(CIRCLE));
            getConstraints().setWidth(new PixelConstraint(CIRCLE));

            circle.radiusToken(Tokens.RADIUS_FULL)
                .fill(t -> isDisabled() ? t.get(Tokens.SURFACE_VARIANT) : selected() ? t.get(Tokens.PRIMARY) : t.get(Tokens.SURFACE))
                .border(t -> isFocused() ? t.get(Tokens.BORDER_FOCUS)
                    : selected() ? t.get(Tokens.PRIMARY)
                    : isHovering() ? Colors.mix(t.get(Tokens.BORDER), t.get(Tokens.TEXT), 0.3f) : t.get(Tokens.BORDER));
            circle.getConstraints().setX(new PixelConstraint(0f));
            circle.getConstraints().setY(new CenterConstraint());
            circle.getConstraints().setWidth(new PixelConstraint(CIRCLE));
            circle.getConstraints().setHeight(new PixelConstraint(CIRCLE));
            addChild(circle);

            dot.radiusToken(Tokens.RADIUS_FULL)
                .fill(t -> selected() ? t.get(Tokens.ON_PRIMARY) : Colors.transparent(t.get(Tokens.ON_PRIMARY)))
                .border(t -> selected() ? t.get(Tokens.ON_PRIMARY) : Colors.transparent(t.get(Tokens.ON_PRIMARY)));
            dot.getConstraints().setX(new CenterConstraint());
            dot.getConstraints().setY(new CenterConstraint());
            dot.getConstraints().setWidth(new PixelConstraint(DOT));
            dot.getConstraints().setHeight(new PixelConstraint(DOT));
            circle.content().addChild(dot);

            text = new Label(label);
            text.getConstraints().setX(new PixelConstraint(CIRCLE + 8f));
            text.getConstraints().setY(new CenterConstraint());
            addChild(text);
        }

        private boolean selected() { return Objects.equals(value.get(), item); }

        @Override
        protected void clicked() { if (!isDisabled()) value.set(item); }

        @Override
        protected void onFrame() {
            float w = CIRCLE + 8f + text.getWidth();
            if (w == appliedWidth) return;
            appliedWidth = w;
            getConstraints().setWidth(new PixelConstraint(w));
        }

        @Override
        protected void restyle(Theme t, boolean animate) {
            circle.refresh(animate);
            dot.refresh(animate);
            text.refresh(animate);
        }
    }
}
