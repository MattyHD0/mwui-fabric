package dev.mwtty.mwui.component.select;

import dev.mwtty.mwui.component.display.Chip;
import dev.mwtty.mwui.component.layout.VirtualFlow;
import dev.mwtty.mwui.component.layout.Stack;
import dev.mwtty.mwui.state.Observable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.function.Function;

/** Pick any number of items: the chosen ones show as removable chips, a dropdown adds from the rest. */
public class MultiSelect<T> extends Stack {
    private List<T> all;
    private final Function<T, String> labeler;
    private final Observable<List<T>> value;
    private final VirtualFlow chips = new VirtualFlow(20f, (i, t) -> Chip.widthOf(text(i), true, t), this::chip);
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

    /**
     * Replaces the items to choose from, also while the list is open (for example when they finish loading).
     * The chosen ones are kept, even those that are not among the new items.
     */
    public MultiSelect<T> setItems(List<T> items) {
        all = List.copyOf(items);
        updateAdder();
        return this;
    }

    private void remove(T item) {
        List<T> next = new ArrayList<>(value.get());
        next.remove(item);
        value.set(List.copyOf(next));
    }

    private String text(int index) { return labeler.apply(value.get().get(index)); }

    private Chip chip(int index) {
        T item = value.get().get(index);
        return new Chip(labeler.apply(item)).onRemove(() -> remove(item));
    }

    private void rebuild() {
        updateAdder();
        chips.reset(value.get().size());
    }

    private void updateAdder() {
        List<T> rest = new ArrayList<>(all);
        rest.removeAll(new HashSet<>(value.get()));
        adder.setItems(rest);
    }
}
