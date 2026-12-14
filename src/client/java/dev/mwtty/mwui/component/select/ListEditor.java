package dev.mwtty.mwui.component.select;

import dev.mwtty.mwui.component.button.Button;
import dev.mwtty.mwui.component.input.TextInput;
import dev.mwtty.mwui.component.layout.Stack;
import dev.mwtty.mwui.core.Deferred;
import dev.mwtty.mwui.state.Observable;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.constraints.PixelConstraint;

import java.util.ArrayList;
import java.util.List;

/** Editable list of strings: edit in place, reorder with ^ and v, remove with x, add with a button. */
public class ListEditor extends Stack {
    private final Observable<List<String>> value;
    private final Stack rows = Stack.vertical().gap(4f);
    private boolean editing;

    public ListEditor(List<String> initial) {
        super(Direction.VERTICAL);
        gap(6f);
        // Sized by its content, not 100% of the parent: it is often placed inside a row whose own width
        // comes from its children, and the two would then ask each other forever (StackOverflowError).
        getConstraints().setWidth(new gg.essential.elementa.constraints.ChildBasedMaxSizeConstraint());
        rows.getConstraints().setWidth(new gg.essential.elementa.constraints.ChildBasedMaxSizeConstraint());
        value = Observable.of(List.copyOf(initial));
        Button addButton = new Button("+ Add", Button.Variant.OUTLINE).size(Button.Size.SM).onClick(() -> {
            List<String> next = new ArrayList<>(value.get());
            next.add("");
            value.set(List.copyOf(next));
        });
        add(rows, addButton);
        value.onChange(v -> { if (!editing) rebuild(); });
        rebuild();
    }

    public Observable<List<String>> value() { return value; }

    private void change(java.util.function.Consumer<List<String>> edit) {
        List<String> next = new ArrayList<>(value.get());
        edit.accept(next);
        value.set(List.copyOf(next));
    }

    /** Rows are replaced at the end of the tick: this runs from button clicks, mid-event. */
    private void rebuild() {
        List<String> items = value.get();
        Deferred.later(() -> {
            for (UIComponent c : new ArrayList<>(rows.getChildren())) rows.removeChild(c);
            for (int i = 0; i < items.size(); i++) rows.add(row(i, items.get(i), items.size()));
        });
    }

    private UIComponent row(int index, String text, int count) {
        TextInput field = new TextInput("Value");
        field.getConstraints().setWidth(new PixelConstraint(130f));
        field.setText(text);
        field.value().onChange(s -> {
            editing = true; // typing must not rebuild the rows (that would drop focus)
            try {
                change(list -> { if (index < list.size()) list.set(index, s); });
            } finally {
                editing = false;
            }
        });
        Button up = small("^", () -> change(l -> { if (index > 0) java.util.Collections.swap(l, index, index - 1); }));
        Button down = small("v", () -> change(l -> { if (index < l.size() - 1) java.util.Collections.swap(l, index, index + 1); }));
        Button remove = small("x", () -> change(l -> { if (index < l.size()) l.remove(index); }));
        up.setDisabled(index == 0);
        down.setDisabled(index == count - 1);
        Stack r = Stack.horizontal().gap(4f);
        r.add(field, up, down, remove);
        return r;
    }

    private static Button small(String text, Runnable action) {
        return new Button(text, Button.Variant.GHOST).size(Button.Size.SM).onClick(action);
    }
}
