package dev.mwtty.mwui.component.button;

import dev.mwtty.mwui.component.layout.Stack;

/** Row of related buttons packed closely together. */
public class ButtonGroup extends Stack {
    public ButtonGroup(Button... buttons) {
        super(Direction.HORIZONTAL);
        gap(2f);
        add(buttons);
    }
}
