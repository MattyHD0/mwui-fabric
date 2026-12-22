package dev.mwtty.mwui.component.select;

import dev.mwtty.mwui.core.Sizes;
import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.component.feedback.Popover;
import dev.mwtty.mwui.component.input.TextInput;
import dev.mwtty.mwui.component.layout.ScrollPanel;
import dev.mwtty.mwui.component.layout.VirtualList;
import dev.mwtty.mwui.core.Animator;
import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.core.RoundedBox;
import dev.mwtty.mwui.state.Observable;
import dev.mwtty.mwui.theme.Colors;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.components.UIBlock;
import gg.essential.elementa.components.UIContainer;
import gg.essential.elementa.constraints.AdditiveConstraint;
import gg.essential.elementa.constraints.CenterConstraint;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;
import gg.essential.universal.UKeyboard;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * Select box: click (or Enter / Down) opens a floating list, optionally with a search field. Keyboard:
 * Up/Down move, Enter picks, Esc closes, and typing goes to the search field. The selected item is {@link #value()} (null = nothing selected).
 */
public class Dropdown<T> extends RoundedBox {
    private static final float ROW_H = 18f, SEARCH_H = 20f, SCROLLBAR_W = 8f;
    private static final int MAX_ROWS = 8;
    private static final float BOTTOM_MARGIN = 4f;

    private final Observable<T> value;
    private List<T> items;
    private Function<T, String> labeler = String::valueOf;
    private String placeholder = "Select...";
    private boolean searchable;

    private final Label label = new Label("");
    private final List<UIBlock> chevron = new ArrayList<>();
    private final Popover popover = new Popover();
    private final ScrollPanel list = new ScrollPanel(0f);
    /** Invisible block under the list, BOTTOM_MARGIN tall: the popover is as tall as its content, so this adds the bottom margin. */
    private final UIContainer tail = new UIContainer();
    private TextInput search;
    /** Items that match the search, in list order. */
    private List<T> shown = List.of();
    private final VirtualList rows = new VirtualList(ROW_H, i -> new Row(shown.get(i), i));
    private int highlight;
    private float appliedHeight = Float.NaN;

    public Dropdown(List<T> items, T initial) {
        this.items = new ArrayList<>(items);
        this.value = Observable.of(initial);
        setFocusable(true);
        getConstraints().setWidth(new PixelConstraint(160f));

        label.color(t -> value.get() == null ? t.get(Tokens.TEXT_MUTED)
            : isDisabled() ? t.get(Tokens.TEXT_DISABLED) : t.get(Tokens.TEXT));
        label.getConstraints().setX(new PixelConstraint(8f));
        label.getConstraints().setY(new CenterConstraint());
        content().addChild(label);

        // pixel-art chevron: 7/5/3/1 wide rows
        UIContainer arrow = new UIContainer();
        arrow.getConstraints().setX(new PixelConstraint(8f, true, false));
        arrow.getConstraints().setY(new CenterConstraint());
        arrow.getConstraints().setWidth(new PixelConstraint(7f));
        arrow.getConstraints().setHeight(new PixelConstraint(4f));
        content().addChild(arrow);
        for (int i = 0; i < 4; i++) {
            UIBlock row = new UIBlock(new Color(0, 0, 0, 0));
            row.getConstraints().setX(new PixelConstraint(i));
            row.getConstraints().setY(new PixelConstraint(i));
            row.getConstraints().setWidth(new PixelConstraint(7 - 2 * i));
            row.getConstraints().setHeight(new PixelConstraint(1f));
            arrow.addChild(row);
            chevron.add(row);
        }

        popover.matchAnchorWidth(true);
        // The search field is not focused on open, which would hide its placeholder: typing moves there instead.
        // Minecraft only sends typed characters while something has asked for text input.
        popover.onShow(() -> { if (search != null) UKeyboard.INSTANCE.startTextInput(this); });
        popover.onClose(() -> {
            UKeyboard.INSTANCE.stopTextInput(this);
            refresh(true);
        });
        onKeyTypeConsumer((ch, keyCode) -> typeToSearch(ch));
        list.getConstraints().setX(new PixelConstraint(0f));
        list.getConstraints().setWidth(new RelativeConstraint(1f));
        list.add(rows);
        popover.autoHeight();
        popover.body().addChild(list);
        tail.getConstraints().setX(new PixelConstraint(0f));
        tail.getConstraints().setWidth(new PixelConstraint(1f));
        tail.getConstraints().setHeight(new PixelConstraint(BOTTOM_MARGIN));
        popover.body().addChild(tail);

        value.onChange(v -> {
            label.setText(display(v));
            refresh(true);
        });
        label.setText(display(initial));
    }

    public static <E extends Enum<E>> Dropdown<E> ofEnum(Class<E> type, E initial) {
        return new Dropdown<>(List.of(type.getEnumConstants()), initial);
    }

    // ---- configuration ----

    public Dropdown<T> labeler(Function<T, String> labeler) {
        this.labeler = labeler;
        label.setText(display(value.get()));
        return this;
    }

    public Dropdown<T> placeholder(String placeholder) {
        this.placeholder = placeholder;
        label.setText(display(value.get()));
        return this;
    }

    /** Adds a search field above the list that filters by label. */
    public Dropdown<T> searchable(boolean searchable) {
        this.searchable = searchable;
        return this;
    }

    /** Replaces the items. If the list is open it is updated in place, keeping the search and the highlighted item. */
    public Dropdown<T> setItems(List<T> items) {
        this.items = new ArrayList<>(items);
        if (popover.isOpen()) {
            T current = highlight < shown.size() ? shown.get(highlight) : null;
            rebuild(search != null ? search.getText() : "");
            int kept = current != null ? shown.indexOf(current) : -1;
            if (kept >= 0) highlight = kept;
        }
        return this;
    }

    public Observable<T> value() { return value; }

    public T getValue() { return value.get(); }

    public Dropdown<T> setValue(T v) {
        value.set(v);
        return this;
    }

    private String display(T v) { return v == null ? placeholder : labeler.apply(v); }

    // ---- open / close ----

    public boolean isOpen() { return popover.isOpen(); }

    private void open() {
        if (isDisabled() || popover.isOpen()) return;
        if (searchable && search == null) buildSearch();
        if (search != null) search.setText("");
        rebuild("");
        popover.show(this);
        refresh(true);
    }

    private void closeList() {
        popover.close();
        if (search != null && search.isFocused()) requestFocus();
    }

    private void buildSearch() {
        search = new TextInput("Search...");
        search.getConstraints().setX(new PixelConstraint(0f));
        search.getConstraints().setY(new PixelConstraint(0f));
        search.getConstraints().setWidth(new RelativeConstraint(1f));
        search.value().onChange(this::rebuild);
        search.input().onKeyTypeConsumer((ch, keyCode) -> onListKey(keyCode));
        popover.body().addChild(search);
    }

    private void rebuild(String filter) {
        String q = filter == null ? "" : filter.toLowerCase(Locale.ROOT).trim();
        int selected = -1;
        List<T> matches = new ArrayList<>();
        for (T item : items) {
            if (!q.isEmpty() && !labeler.apply(item).toLowerCase(Locale.ROOT).contains(q)) continue;
            if (java.util.Objects.equals(item, value.get())) selected = matches.size();
            matches.add(item);
        }
        shown = matches;
        highlight = Math.max(0, selected);
        rows.reset(shown.size());
        rows.getConstraints().setWidth(shown.size() > MAX_ROWS ? Sizes.relativeMinus(SCROLLBAR_W) : new RelativeConstraint(1f));
        list.getConstraints().setY(new PixelConstraint(search != null ? SEARCH_H + 4f : 0f));
        float listH = Math.max(1, Math.min(shown.size(), MAX_ROWS)) * ROW_H;
        list.getConstraints().setHeight(new PixelConstraint(listH));
        tail.getConstraints().setY(new PixelConstraint((search != null ? SEARCH_H + 4f : 0f) + listH));
    }

    private void pick(T item) {
        closeList(); // first, so that listeners changing the items do not alter the list while it fades out
        value.set(item);
    }

    private void moveHighlight(int delta) {
        if (shown.isEmpty()) return;
        int next = Math.max(0, Math.min(shown.size() - 1, highlight + delta));
        if (next == highlight) return;
        highlight = next;
        rows.forEachVisible(r -> ((MWComponent) r).refresh(true));
        float top = next * ROW_H;
        float view = Math.min(shown.size(), MAX_ROWS) * ROW_H;
        float offset = list.scroll().getVerticalOffset();
        if (top + offset < 0f) list.scroll().scrollTo(0f, -top, true);
        else if (top + ROW_H + offset > view) list.scroll().scrollTo(0f, -(top + ROW_H - view), true);
    }

    /** A character typed with the list open and the focus still on the control: starts the search with it. */
    private void typeToSearch(char ch) {
        if (search == null || !popover.isOpen() || Character.isISOControl(ch)) return;
        if (ch == ' ' && search.getText().isEmpty()) return; // the Space that opened the list
        search.setText(search.getText() + ch);
        search.requestFocus();
    }

    private void onListKey(int keyCode) {
        if (keyCode == UKeyboard.KEY_DOWN) moveHighlight(1);
        else if (keyCode == UKeyboard.KEY_UP) moveHighlight(-1);
        else if (keyCode == UKeyboard.KEY_ENTER) { if (!shown.isEmpty()) pick(shown.get(highlight)); }
        else if (keyCode == UKeyboard.KEY_ESCAPE) closeList();
    }

    // ---- input on the closed control ----

    @Override
    protected void clicked() {
        if (popover.isOpen()) closeList();
        else open();
    }

    @Override
    protected void activate() {
        if (popover.isOpen() && !shown.isEmpty()) pick(shown.get(highlight));
        else open();
    }

    @Override
    protected void onKey(char ch, int keyCode) {
        if (keyCode == UKeyboard.KEY_DOWN || keyCode == UKeyboard.KEY_UP) {
            if (!popover.isOpen()) open();
            else onListKey(keyCode);
        }
    }

    @Override
    protected boolean escape() {
        if (!popover.isOpen()) return false;
        closeList();
        return true;
    }

    // ---- styling ----

    @Override
    protected Color resolveFill(Theme t) {
        if (isDisabled()) return t.get(Tokens.SURFACE_VARIANT);
        return isHovering() || popover.isOpen() ? Colors.mix(t.get(Tokens.SURFACE), t.get(Tokens.TEXT), 0.05f) : t.get(Tokens.SURFACE);
    }

    @Override
    protected Color resolveBorder(Theme t) {
        if (isFocused() || popover.isOpen()) return t.get(Tokens.BORDER_FOCUS);
        if (isDisabled()) return Colors.alpha(t.get(Tokens.BORDER), 0.5f);
        return isHovering() ? Colors.mix(t.get(Tokens.BORDER), t.get(Tokens.TEXT), 0.3f) : t.get(Tokens.BORDER);
    }

    @Override
    protected void restyle(Theme t, boolean animate) {
        super.restyle(t, animate);
        label.refresh(animate);
        Color arrow = isDisabled() ? t.get(Tokens.TEXT_DISABLED) : t.get(Tokens.TEXT_MUTED);
        for (UIBlock b : chevron) Animator.color(b, arrow, t, animate);
        float h = t.get(Tokens.CONTROL_HEIGHT_MD);
        if (h != appliedHeight) {
            appliedHeight = h;
            getConstraints().setHeight(new PixelConstraint(h));
        }
    }

    // ---- list rows ----

    private final class Row extends RoundedBox {
        final T item;
        final int index;

        Row(T item, int index) {
            this.item = item;
            this.index = index;
            radiusToken(Tokens.RADIUS_SM);
            getConstraints().setX(new PixelConstraint(0f));
            getConstraints().setWidth(new RelativeConstraint(1f));
            getConstraints().setHeight(new PixelConstraint(ROW_H));
            fill(t -> highlight == this.index || isHovering() ? t.get(Tokens.SURFACE_VARIANT)
                : isSelected() ? Colors.alpha(t.get(Tokens.PRIMARY), 0.18f)
                : Colors.transparent(t.get(Tokens.SURFACE)));
            border(t -> Colors.transparent(t.get(Tokens.SURFACE)));
            Label text = new Label(labeler.apply(item)).color(t -> isSelected() ? t.get(Tokens.PRIMARY) : t.get(Tokens.TEXT));
            text.getConstraints().setX(new PixelConstraint(8f));
            text.getConstraints().setY(new CenterConstraint());
            content().addChild(text);
        }

        private boolean isSelected() { return java.util.Objects.equals(item, value.get()); }

        @Override
        protected void clicked() { pick(item); }

        @Override
        protected void restyle(Theme t, boolean animate) {
            super.restyle(t, animate);
            for (var child : content().getChildren()) {
                if (child instanceof Label l) l.refresh(animate);
            }
        }
    }
}
