package dev.mwtty.mwui.screen;

import dev.mwtty.mwui.component.button.Button;
import dev.mwtty.mwui.component.display.Badge;
import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.component.display.Paragraph;
import dev.mwtty.mwui.component.layout.Stack;
import dev.mwtty.mwui.config.ControlRegistry;
import dev.mwtty.mwui.config.Option;
import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.core.RoundedBox;
import dev.mwtty.mwui.core.Sizes;
import dev.mwtty.mwui.theme.Colors;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.constraints.CenterConstraint;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;
import gg.essential.elementa.dsl.BasicConstraintsKt;

/**
 * One line of a config screen: name, description and "restart" badge on the left; the option's control and a
 * Reset button (greyed out while the value is the default) on the right. Grows to fit tall controls.
 */
public class SettingRow extends RoundedBox {
    private static final float PAD = 10f, RESET_W = 52f, GAP = 8f, MIN_TEXT_W = 140f, MIN_CONTROL_W = 110f, MIN_HEIGHT = 40f;

    private final Option<?> option;
    private final Label name;
    private final Button reset;
    private final Stack text = Stack.vertical().gap(3f);
    private final MWComponent control;
    private final Label error = new Label("")
        .color(t -> Colors.readable(t.get(Tokens.DANGER), t.get(Tokens.SURFACE), t.get(Tokens.TEXT)));
    private boolean errorShown;
    private float[] applied = new float[0];

    public SettingRow(Option<?> option) {
        this.option = option;
        radiusToken(Tokens.RADIUS_LG);
        fillToken(Tokens.SURFACE); // not SURFACE_VARIANT: switches that are off and slider tracks have that color
        getConstraints().setWidth(new RelativeConstraint(1f));
        getConstraints().setHeight(new PixelConstraint(MIN_HEIGHT));

        name = new Label(option.name());
        Stack nameRow = Stack.horizontal().gap(6f);
        nameRow.add(name);
        if (option.requiresRestart()) nameRow.add(new Badge("Restart", Badge.Tone.WARNING));
        text.add(nameRow);
        if (!option.description().isEmpty()) text.add(new Paragraph(option.description()).color(Tokens.TEXT_MUTED));
        text.getConstraints().setX(new PixelConstraint(PAD));
        text.getConstraints().setY(new PixelConstraint(PAD));
        text.getConstraints().setWidth(Sizes.relativeMinus(PAD * 2));
        content().addChild(text);
        error.getConstraints().setX(new PixelConstraint(PAD));
        error.getConstraints().setY(new PixelConstraint(PAD));
        content().addChild(error);

        control = ControlRegistry.create(option);
        control.getConstraints().setX(new PixelConstraint(PAD + RESET_W, true, false));
        control.getConstraints().setY(new CenterConstraint());
        Sizes.limitWidth(control, BasicConstraintsKt.basicWidthConstraint(c -> maxControlWidth(c.getParent().getWidth())));
        content().addChild(control);

        reset = new Button("Reset", Button.Variant.GHOST).size(Button.Size.SM).onClick(option::reset);
        reset.getConstraints().setX(new PixelConstraint(PAD, true, false));
        reset.getConstraints().setY(new CenterConstraint());
        content().addChild(reset);

        // the option outlives the row, so its listeners must not hold it
        option.value().onChange(this, (row, v) -> { row.syncState(); row.syncError(); });
        option.enabled().onChange(this, (row, e) -> row.syncState());
        syncState();
        syncError();
    }

    public Option<?> option() { return option; }

    /** What the text leaves for the control or, when that is too little, a line of its own up to Reset. */
    private static float maxControlWidth(float rowW) {
        float beside = rowW - (PAD * 2 + RESET_W + GAP + MIN_TEXT_W);
        return beside >= MIN_CONTROL_W ? beside : Math.max(0f, rowW - PAD * 2 - RESET_W);
    }

    /** Shows the option's validation message under the description, if it has one. */
    private void syncError() {
        String message = option.error();
        errorShown = message != null;
        error.setText(message != null ? message : "");
        applied = new float[0]; // re-run the row layout with the new height
    }

    private void syncState() {
        reset.setDisabled(option.isDefault() || !option.isEnabled());
        name.setDisabled(!option.isEnabled());
    }

    @Override
    protected void restyle(Theme t, boolean animate) {
        super.restyle(t, animate);
        name.refresh(animate);
    }

    /**
     * The control and Reset go on the right of the text. In narrow rows (small windows, large GUI scales) the control
     * shrinks to leave the text {@code MIN_TEXT_W}; when it would get too small it moves below the text, still on
     * the right, and the row grows, so nothing overlaps or wraps one letter per line.
     */
    @Override
    protected void onFrame() {
        super.onFrame();
        float rowW = getWidth(), controlW = control.getWidth(), controlH = control.getHeight();
        float sideTextW = rowW - (PAD * 2 + RESET_W + controlW + GAP);
        boolean stacked = sideTextW < MIN_TEXT_W - 1f; // widths are rounded to whole pixels
        float textW = Math.max(20f, stacked ? rowW - PAD * 2 : sideTextW);
        float textH = text.getHeight();
        float errH = errorShown ? error.getHeight() + 3f : 0f;
        float height = stacked
            ? PAD + textH + 6f + Math.max(controlH, 20f) + errH + PAD
            : Math.max(MIN_HEIGHT, Math.max(textH + errH + 2f * PAD, controlH + 16f));
        float[] next = {stacked ? 1f : 0f, textW, textH, controlH, errorShown ? 1f : 0f, errH, height};
        if (java.util.Arrays.equals(next, applied)) return;
        applied = next;

        text.getConstraints().setWidth(new PixelConstraint(textW));
        // a name with no description is centred next to the control instead of hugging the top; the validation
        // message counts as part of the block, so it is centred with the name rather than drawn over it
        float top = !stacked && option.description().isEmpty() ? Math.max(PAD, (height - textH - errH) / 2f) : PAD;
        text.getConstraints().setY(new PixelConstraint(top));
        getConstraints().setHeight(new PixelConstraint(height));
        // the message sits under the description (wide rows) or under the control (stacked rows)
        error.getConstraints().setY(new PixelConstraint(stacked ? PAD + textH + 6f + Math.max(controlH, 20f) + 3f : top + textH + 3f));
        if (stacked) {
            float y = PAD + textH + 6f;
            control.getConstraints().setY(new PixelConstraint(y));
            reset.getConstraints().setY(new PixelConstraint(y));
        } else {
            control.getConstraints().setY(new CenterConstraint());
            reset.getConstraints().setY(new CenterConstraint());
        }
    }
}
