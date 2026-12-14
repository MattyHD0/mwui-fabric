package dev.mwtty.mwui.component.feedback;

import dev.mwtty.mwui.component.button.Button;
import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.component.display.Paragraph;
import dev.mwtty.mwui.component.layout.Stack;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.constraints.PixelConstraint;

/** Ready-made confirm / alert dialogs built on {@link Modal}. */
public final class Dialog {
    private Dialog() {}

    /** Title, message and Cancel / confirm buttons. {@code onConfirm} runs after the dialog closes. */
    public static Modal confirm(UIComponent owner, String title, String message, String confirmText, boolean danger, Runnable onConfirm) {
        Modal modal = new Modal(300f);
        Button cancel = new Button("Cancel", Button.Variant.OUTLINE).onClick(modal::close);
        Button ok = new Button(confirmText, danger ? Button.Variant.DANGER : Button.Variant.PRIMARY).onClick(() -> {
            modal.close();
            onConfirm.run();
        });
        build(modal, title, message, cancel, ok);
        modal.show(owner);
        return modal;
    }

    public static Modal alert(UIComponent owner, String title, String message) {
        Modal modal = new Modal(300f);
        build(modal, title, message, new Button("OK").onClick(modal::close));
        modal.show(owner);
        return modal;
    }

    private static void build(Modal modal, String title, String message, Button... buttons) {
        Stack column = Stack.vertical().gap(Tokens.SPACING_LG);
        column.getConstraints().setWidth(new gg.essential.elementa.constraints.RelativeConstraint(1f));
        Stack row = Stack.horizontal().gap(Tokens.SPACING_MD);
        row.getConstraints().setX(new PixelConstraint(0f, true, false));
        row.add(buttons);
        column.add(Label.heading(title), new Paragraph(message).color(Tokens.TEXT_MUTED), row);
        modal.body().addChild(column);
    }
}
