package dev.mwtty.mwui.component.select;

import dev.mwtty.mwui.component.display.Chip;
import dev.mwtty.mwui.component.layout.Flow;
import dev.mwtty.mwui.component.layout.Stack;
import dev.mwtty.mwui.state.Observable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Pick any number of items: the chosen ones show as removable chips, a dropdown adds from the rest. */
public class MultiSelect<T> extends Stack {
    private final List<T> all;
    private final Function<T, String> labeler;
    private final Observable<List<T>> value;
    private final Flow chips = new Flow();
    private final Dropdown<T> adder;

    public MultiSelect(List<T> items, List<T> initial) { this(items, initial, String::valueOf); }

    public MultiSelect(List<T> items, List<T> initial, Function<T, String> labeler) {
        super(Direction.VERTICAL);
        gap(6f);
        this.all = List.copyOf(items);
        this.labeler = labeler;
        this.value = Observable.of(List.copyOf(initial));
        adder = new Dropdown<T>(List.of(), null).labeler(labeler).placeholder("Add...").searchable(true);
        add(chips, adder);
        adder.value().onChange(picked -> {
            if (picked == null) return;
            List<T> next = new ArrayList<>(value.get());
            next.add(picked);
            adder.setValue(null);
            value.set(List.copyOf(next));
        });
        value.onChange(v -> rebuild());
        rebuild();
    }

    public Observable<List<T>> value() { return value; }

    private void remove(T item) {
        List<T> next = new ArrayList<>(value.get());
        next.remove(item);
        value.set(List.copyOf(next));
    }

    private void rebuild() {
        List<T> selected = value.get();
        List<T> rest = new ArrayList<>(all);
        rest.removeAll(selected);
        adder.setItems(rest);
        chips.clearLater(() -> {
            for (T item : selected) {
                Chip chip = new Chip(labeler.apply(item));
                chip.onRemove(() -> remove(item));
                chips.add(chip);
            }
        });
    }
}
