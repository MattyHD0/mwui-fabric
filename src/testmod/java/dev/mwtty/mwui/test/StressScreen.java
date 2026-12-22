package dev.mwtty.mwui.test;

import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.component.input.TextInput;
import dev.mwtty.mwui.component.layout.ScrollPanel;
import dev.mwtty.mwui.component.layout.Stack;
import dev.mwtty.mwui.component.select.Dropdown;
import dev.mwtty.mwui.component.select.ListEditor;
import dev.mwtty.mwui.component.select.MultiSelect;
import dev.mwtty.mwui.component.toggle.RadioGroup;
import dev.mwtty.mwui.core.RoundedBox;
import dev.mwtty.mwui.core.Sizes;
import dev.mwtty.mwui.screen.MWScreen;
import dev.mwtty.mwui.theme.Themes;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.universal.UKeyboard;
import gg.essential.universal.UScreen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

/** One list component holding many items, with the frame rate and the CPU time the UI takes per frame on top. */
public class StressScreen extends MWScreen {
    public enum Kind {
        /** Nothing but the header: what an MWUI screen costs by itself. */
        EMPTY,
        /** Dropdown with every item in its open list. */
        DROPDOWN,
        /** MultiSelect with three items chosen; the rest are in its (closed) dropdown. */
        MULTISELECT,
        /** MultiSelect with every item chosen, so each one is a chip. */
        CHIPS,
        EDITOR,
        RADIO
    }

    final Kind kind;
    final int count;
    /** Milliseconds spent building the components, before the first frame. */
    final double buildMs;
    /** Per frame: CPU time of the UI, and time since the previous frame. */
    final List<Double> uiMs = new ArrayList<>(), frameMs = new ArrayList<>();

    private final Label stats = new Label("");
    private UIComponent subject;
    private Runnable open = () -> {};
    private Runnable action = () -> {};
    private boolean opened;
    private long lastFrame, lastStats;
    private int statsFrom;

    public StressScreen(Kind kind, int count) {
        super(Themes.DARK, null);
        this.kind = kind;
        this.count = count;
        long start = System.nanoTime();

        RoundedBox background = new RoundedBox();
        background.getConstraints().setX(new PixelConstraint(10f));
        background.getConstraints().setY(new PixelConstraint(10f));
        background.getConstraints().setWidth(Sizes.relativeMinus(20f));
        background.getConstraints().setHeight(Sizes.relativeMinus(20f));
        root().addChild(background);
        stats.getConstraints().setX(new PixelConstraint(8f));
        stats.getConstraints().setY(new PixelConstraint(8f));
        background.content().addChild(stats);

        subject = subject(IntStream.rangeClosed(1, count).mapToObj(i -> "Item " + i).toList());
        if (subject != null) {
            ScrollPanel scroll = new ScrollPanel();
            scroll.getConstraints().setX(new PixelConstraint(8f));
            scroll.getConstraints().setY(new PixelConstraint(26f));
            scroll.getConstraints().setWidth(Sizes.relativeMinus(16f));
            scroll.getConstraints().setHeight(Sizes.relativeMinus(34f));
            Stack content = Stack.vertical().gap(6f).add(Label.muted(count + " items"), subject);
            content.getConstraints().setWidth(Sizes.relativeMinus(12f));
            scroll.add(content);
            background.content().addChild(scroll);
        }
        buildMs = (System.nanoTime() - start) / 1e6;
    }

    private UIComponent subject(List<String> items) {
        return switch (kind) {
            case EMPTY -> null;
            case DROPDOWN -> {
                Dropdown<String> d = new Dropdown<>(items, items.getFirst()).searchable(true);
                open = () -> {
                    d.requestFocus();
                    d.keyType('\n', UKeyboard.KEY_ENTER);
                    if (!d.isOpen()) throw new IllegalStateException("dropdown did not open");
                };
                action = () -> search(root()).setText("1"); // one key typed in the search field
                yield d;
            }
            case MULTISELECT, CHIPS -> {
                MultiSelect<String> m = new MultiSelect<>(items, kind == Kind.CHIPS ? items : items.subList(0, 3));
                action = () -> m.value().set(m.value().get().subList(1, m.value().get().size())); // remove one chip
                yield m;
            }
            case EDITOR -> {
                ListEditor e = new ListEditor(items);
                action = () -> e.value().set(e.value().get().subList(1, count)); // remove one row
                yield e;
            }
            case RADIO -> {
                RadioGroup<String> r = new RadioGroup<>(items, items.getFirst());
                action = () -> r.value().set(items.get(1));
                yield r;
            }
        };
    }

    private static TextInput search(UIComponent c) {
        if (c instanceof TextInput t) return t;
        for (UIComponent child : c.getChildren()) {
            TextInput t = search(child);
            if (t != null) return t;
        }
        return null;
    }

    /** What a user would typically do with the component: search, remove an item, pick another one. */
    void act() { action.run(); }

    /** Components in the window, to relate the cost to the size of the tree. */
    int components() { return size(getWindow()); }

    private static int size(UIComponent c) {
        int n = 1;
        for (UIComponent child : c.getChildren()) n += size(child);
        return n;
    }

    boolean failed() { return getWindow().getHasErrored(); }

    @Override
    public void onTick() {
        super.onTick();
        if (!opened && !uiMs.isEmpty()) {
            opened = true;
            open.run();
        }
    }

    @Override
    public UScreen.RenderState uExtractRenderState(int mouseX, int mouseY, float delta) {
        long start = System.nanoTime();
        UScreen.RenderState state = super.uExtractRenderState(mouseX, mouseY, delta);
        long end = System.nanoTime();
        uiMs.add((end - start) / 1e6);
        if (lastFrame != 0) frameMs.add((start - lastFrame) / 1e6);
        lastFrame = start;
        if (end - lastStats > 500_000_000L && frameMs.size() > statsFrom) {
            double frame = average(frameMs.subList(statsFrom, frameMs.size()));
            stats.setText(String.format(Locale.ROOT, "%s x%d   %.0f FPS   UI %.2f ms/frame   build %.0f ms",
                kind, count, 1000 / frame, average(uiMs.subList(statsFrom, uiMs.size())), buildMs));
            statsFrom = frameMs.size();
            lastStats = end;
        }
        return state;
    }

    static double average(List<Double> values) {
        return values.stream().mapToDouble(d -> d).average().orElse(0);
    }
}
