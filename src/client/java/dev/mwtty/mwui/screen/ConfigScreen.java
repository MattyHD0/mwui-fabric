package dev.mwtty.mwui.screen;

import dev.mwtty.mwui.component.button.Button;
import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.component.feedback.Dialog;
import dev.mwtty.mwui.component.input.SearchBar;
import dev.mwtty.mwui.component.layout.Collapsible;
import dev.mwtty.mwui.component.layout.Panel;
import dev.mwtty.mwui.component.layout.ScrollPanel;
import dev.mwtty.mwui.component.layout.Sidebar;
import dev.mwtty.mwui.component.layout.Stack;
import dev.mwtty.mwui.component.layout.Tabs;
import dev.mwtty.mwui.config.ConfigCategory;
import dev.mwtty.mwui.config.ConfigEntry;
import dev.mwtty.mwui.config.ConfigManager;
import dev.mwtty.mwui.config.ConfigSection;
import dev.mwtty.mwui.config.ConfigSpec;
import dev.mwtty.mwui.config.Option;
import dev.mwtty.mwui.core.Deferred;
import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.core.Screens;
import dev.mwtty.mwui.core.Sizes;
import dev.mwtty.mwui.hud.ModHud;
import dev.mwtty.mwui.theme.Colors;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Themes;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.constraints.MinConstraint;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;
import net.minecraft.client.gui.screens.Screen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Settings screen generated from a {@link ConfigSpec}: category sidebar, search, one {@link SettingRow} per
 * option (the ones of a {@link ConfigSection} under its header), and Reset all / Discard / Done. Changes apply live; Done (or Esc) saves and closes, Discard puts back
 * the values the screen was opened with and stays open. {@link ConfigSpec#rememberCategory},
 * {@link ConfigSpec#rememberScroll} and {@link ConfigSpec#rememberState} make it open where it was left.
 */
public class ConfigScreen extends MWScreen {
    /** Left free below the lists: the 20 px of the buttons and 12 above them, the same as the padding of the card below. */
    private static final float FOOTER = 32f;

    private final ConfigSpec spec;
    private final ConfigManager manager;
    private final Map<Option<?>, Object> snapshot = new HashMap<>();
    /** Most recent value of each option that passed its validator. */
    private final Map<Option<?>, Object> lastValid = new HashMap<>();
    private final Map<Option<?>, SettingRow> rows = new HashMap<>();
    private final Map<ConfigSection, SectionRow> sections = new HashMap<>();
    private final Sidebar sidebar;
    private final ScrollPanel categoryScroll = new ScrollPanel(0f);
    private final SearchBar search = new SearchBar();
    private final Stack list = Stack.vertical().gap(8f);
    private final ScrollPanel scrollPanel = new ScrollPanel();
    private final Panel card = new Panel();
    /** Category whose rows are in the list; null while it shows search results. */
    private ConfigCategory shown;
    private final Label restartNote = new Label("")
        .color(t -> Colors.readable(t.get(Tokens.WARNING), t.get(Tokens.BACKGROUND), t.get(Tokens.TEXT)));

    /** @param manager used to save on Done; may be null if you persist some other way. */
    public static ConfigScreen of(ConfigSpec spec, ConfigManager manager, Screen parent) {
        return new ConfigScreen(spec, manager, parent, Themes.DARK);
    }

    public ConfigScreen(ConfigSpec spec, ConfigManager manager, Screen parent, Theme theme) {
        super(theme, parent);
        this.spec = spec;
        this.manager = manager;
        for (Option<?> o : spec.options()) {
            snapshot.put(o, o.get());
            lastValid.put(o, o.get());
            // the options outlive the screen: listeners on them must not hold it, or every opened screen stays in memory
            o.value().onChange(this, (screen, v) -> { if (o.error() == null) screen.lastValid.put(o, v); });
        }

        card.shadow(true).fillToken(Tokens.BACKGROUND);
        card.getConstraints().setX(new gg.essential.elementa.constraints.CenterConstraint());
        card.getConstraints().setY(new gg.essential.elementa.constraints.CenterConstraint());
        card.getConstraints().setWidth(new MinConstraint(new PixelConstraint(780f), new RelativeConstraint(0.95f)));
        card.getConstraints().setHeight(new MinConstraint(new PixelConstraint(480f), new RelativeConstraint(0.92f)));
        root().addChild(card);

        Label title = Label.heading(Option.humanize(spec.modId()) + " settings");
        title.getConstraints().setX(new PixelConstraint(0f));
        title.getConstraints().setY(new PixelConstraint(0f));
        card.add(title);

        // left column: search + categories
        search.getConstraints().setX(new PixelConstraint(0f));
        search.getConstraints().setY(new PixelConstraint(30f));
        card.add(search);

        List<String> names = spec.categories().stream().map(ConfigCategory::name).toList();
        sidebar = new Sidebar(names, initialCategory());
        categoryScroll.getConstraints().setX(new PixelConstraint(0f));
        categoryScroll.getConstraints().setY(new PixelConstraint(58f));
        categoryScroll.getConstraints().setHeight(Sizes.relativeMinus(58f + FOOTER));
        categoryScroll.add(sidebar);
        card.add(categoryScroll);

        // right: rows
        ScrollPanel scroll = scrollPanel;
        scroll.getConstraints().setY(new PixelConstraint(30f));
        scroll.getConstraints().setHeight(Sizes.relativeMinus(30f + FOOTER));
        list.getConstraints().setWidth(Sizes.relativeMinus(12f));
        scroll.add(list);
        card.add(scroll);

        // footer
        restartNote.getConstraints().setX(new PixelConstraint(0f));
        restartNote.getConstraints().setY(new PixelConstraint(0f, true, false));
        Button resetAll = new Button("Reset all", Button.Variant.OUTLINE);
        resetAll.onClick(() -> Dialog.confirm(resetAll, "Reset all settings?",
            "Every setting goes back to its default value.", "Reset", true, spec::resetAll));
        Button discard = new Button("Discard", Button.Variant.SECONDARY).onClick(this::discard);
        Button done = new Button("Done", Button.Variant.PRIMARY).onClick(this::done);
        Stack buttons = Stack.horizontal().gap(8f);
        buttons.add(resetAll, discard, done);
        buttons.getConstraints().setX(new PixelConstraint(0f, true, false));
        buttons.getConstraints().setY(new PixelConstraint(0f, true, false));
        card.add(restartNote, buttons);
        // starting values for the first frame; ColumnLayout narrows them on small windows
        search.getConstraints().setWidth(new PixelConstraint(150f));
        categoryScroll.getConstraints().setWidth(new PixelConstraint(150f));
        scrollPanel.getConstraints().setX(new PixelConstraint(164f));
        scrollPanel.getConstraints().setWidth(Sizes.relativeMinus(164f));
        root().addChild(new ColumnLayout(card));
        root().addChild(new CategoryReveal());

        if (spec.remembersState()) spec.viewState().track("search", search.value());
        sidebar.selected().onChange(i -> rebuild());
        search.value().onChange(s -> rebuild());
        for (Option<?> o : spec.options()) {
            if (o.hidesWhenDisabled()) o.enabled().onChange(this, (screen, e) -> screen.rebuild());
            if (o.requiresRestart()) o.value().onChange(this, (screen, v) -> screen.updateRestartNote());
        }
        // Filled right now, not at the end of the tick: the scroll area divides by its content height, so an
        // empty list on the first frame gives NaN bounds and Elementa aborts the draw (crashing the game).
        apply();
    }

    /** Adds a button that opens the editor of the mod's HUD and comes back here afterwards. */
    public ConfigScreen hud(ModHud hud) {
        Button edit = new Button("Edit HUD", Button.Variant.OUTLINE).size(Button.Size.SM)
            .onClick(() -> Screens.replaceLater(this, hud.editor(this)));
        edit.getConstraints().setX(new PixelConstraint(0f, true, false));
        edit.getConstraints().setY(new PixelConstraint(0f));
        card.add(edit);
        return this;
    }

    /** The category column takes 28% of the card (96 to 150 px), so narrow windows keep room for the rows. */
    private final class ColumnLayout extends MWComponent {
        private final Panel card;
        private float applied = Float.NaN;

        ColumnLayout(Panel card) {
            this.card = card;
            getConstraints().setWidth(new PixelConstraint(0f));
            getConstraints().setHeight(new PixelConstraint(0f));
        }

        @Override
        protected void onFrame() {
            float inner = card.body().getWidth();
            float side = Math.max(96f, Math.min(150f, inner * 0.28f));
            if (inner <= 0f || side == applied) return;
            applied = side;
            search.getConstraints().setWidth(new PixelConstraint(side));
            categoryScroll.getConstraints().setWidth(new PixelConstraint(side));
            scrollPanel.getConstraints().setX(new PixelConstraint(side + 14f));
            scrollPanel.getConstraints().setWidth(Sizes.relativeMinus(side + 14f));
        }
    }

    /**
     * Leaves room for the scrollbar when the categories do not fit, and scrolls just enough to show the selected one
     * when it or the height changes, and the one the keyboard moves to.
     */
    private final class CategoryReveal extends MWComponent {
        private int selected = -1;
        private MWComponent focused;
        private float height = Float.NaN;
        private Boolean overflowing;

        CategoryReveal() {
            getConstraints().setWidth(new PixelConstraint(0f));
            getConstraints().setHeight(new PixelConstraint(0f));
        }

        @Override
        protected void onFrame() {
            float view = categoryScroll.getHeight(), content = sidebar.getHeight();
            if (view <= 0f || content <= 0f) return;
            boolean overflow = content > view + 0.5f;
            if (overflowing == null || overflow != overflowing) {
                overflowing = overflow;
                sidebar.getConstraints().setWidth(overflow ? Sizes.relativeMinus(10f) : new RelativeConstraint(1f));
            }

            MWComponent focus = null;
            for (UIComponent c : sidebar.getChildren()) {
                if (!(c instanceof MWComponent entry)) continue;
                if (entry.isPressed()) return; // moving it away from the cursor before the release would lose the click
                if (entry.isFocused()) focus = entry;
            }
            int now = sidebar.selected().get();
            boolean resized = view != height;
            UIComponent target = null;
            if (now != selected || resized) target = now >= 0 && now < sidebar.getChildren().size() ? sidebar.getChildren().get(now) : null;
            else if (focus != focused) target = focus;
            selected = now;
            focused = focus;
            height = view;
            if (target == null && !resized) return;

            float position = categoryScroll.position(), next = position;
            if (target != null) {
                float top = target.getTop() - sidebar.getTop();
                next = Math.min(top, Math.max(next, top + target.getHeight() - view));
            }
            next = Math.max(0f, Math.min(next, content - view));
            if (next != position) categoryScroll.scrollTo(next);
        }
    }

    /** Options left with an invalid value go back to their last valid one before saving. */
    @SuppressWarnings("unchecked")
    private void revertInvalid() {
        for (Option<?> o : spec.options()) {
            if (o.error() != null) ((Option<Object>) o).set(lastValid.get(o));
        }
    }

    private void done() { close(); }

    /** Saves however the screen goes away: Done, Esc, or the game replacing it (death, portal, disconnect). */
    @Override
    public void onScreenClose() {
        revertInvalid();
        if (!spec.categories().isEmpty()) spec.lastCategory(selectedCategory().id());
        storeScroll();
        if (manager != null) manager.save();
        super.onScreenClose();
    }

    /** Puts every option back to the value it had when the screen opened; the screen stays open. */
    private void discard() {
        restore();
        if (manager != null) manager.save();
        updateRestartNote();
    }

    @SuppressWarnings("unchecked")
    private void restore() {
        snapshot.forEach((o, v) -> ((Option<Object>) o).set(v));
    }

    @Override
    protected void onEscape() { done(); }

    private void updateRestartNote() {
        boolean pending = snapshot.entrySet().stream()
            .anyMatch(e -> e.getKey().requiresRestart() && !java.util.Objects.equals(e.getKey().get(), e.getValue()));
        restartNote.setText(pending ? "Some changes need a restart" : "");
    }

    private SettingRow row(Option<?> o) {
        return rows.computeIfAbsent(o, option -> {
            SettingRow row = new SettingRow(option);
            if (spec.remembersState()) rememberInside(row, "option/" + option.id());
            return row;
        });
    }

    /** The section with these rows in it; it stays open or closed when they change. */
    private SectionRow section(ConfigCategory category, ConfigSection section, List<SettingRow> inside) {
        SectionRow row = sections.computeIfAbsent(section, s -> {
            SectionRow made = new SectionRow(s);
            if (spec.remembersState()) made.remember(spec.viewState(), "section/" + category.id() + "/" + s.id());
            return made;
        });
        row.content(inside.toArray(new UIComponent[0]));
        return row;
    }

    private List<SettingRow> visibleRows(List<Option<?>> options) {
        List<SettingRow> visible = new ArrayList<>();
        for (Option<?> o : options) if (visible(o)) visible.add(row(o));
        return visible;
    }

    /** Connects the sections and tabs under {@code c}, also the ones inside a closed section or another tab. */
    private void rememberInside(UIComponent c, String key) {
        List<? extends UIComponent> children = c.getChildren();
        if (c instanceof Collapsible section) {
            section.remember(spec.viewState(), key);
            children = List.of(section.body());
        } else if (c instanceof Tabs tabs) {
            tabs.remember(spec.viewState(), key);
            children = tabs.pages();
        }
        int i = 0;
        for (UIComponent child : new ArrayList<>(children)) rememberInside(child, key + "/" + i++);
    }

    private static boolean visible(Option<?> o) { return !(o.hidesWhenDisabled() && !o.isEnabled()); }

    /** Rows are swapped at the end of the tick: this runs from clicks and typing, mid-event. */
    private void rebuild() { Deferred.later(this::apply); }

    private int initialCategory() {
        if (!spec.remembersCategory()) return 0;
        List<String> ids = spec.categories().stream().map(ConfigCategory::id).toList();
        return Math.max(0, ids.indexOf(spec.lastCategory()));
    }

    /** Null if there are no categories. */
    private ConfigCategory selectedCategory() {
        if (spec.categories().isEmpty()) return null;
        return spec.categories().get(Math.max(0, Math.min(sidebar.selected().get(), spec.categories().size() - 1)));
    }

    /** The category to show, or null for search results or if there are none. */
    private ConfigCategory current() { return query().isEmpty() ? selectedCategory() : null; }

    private String query() { return search.getText().trim().toLowerCase(Locale.ROOT); }

    private void storeScroll() {
        if (shown != null) spec.scrollPositions().put(shown.id(), scrollPanel.position());
    }

    private void apply() {
        ConfigCategory category = current();
        boolean moved = category != shown;
        if (moved) storeScroll();
        shown = category;
        // the rows are reused, and search results show the ones of a section outside of it
        clear(list);
        for (SectionRow s : sections.values()) clear(s.body());
        list.add(build().toArray(new UIComponent[0]));
        if (moved && spec.remembersScroll()) {
            scrollPanel.scrollTo(category == null ? 0f : spec.scrollPositions().getOrDefault(category.id(), 0f));
        }
    }

    private static void clear(Stack stack) {
        for (UIComponent c : new ArrayList<>(stack.getChildren())) stack.removeChild(c);
    }

    private List<UIComponent> build() {
        String q = query();
        List<UIComponent> items = new ArrayList<>();
        if (q.isEmpty()) {
            ConfigCategory cat = selectedCategory();
            if (cat == null) return List.of(Label.muted("No settings"));
            items.add(Label.heading(cat.name()));
            for (ConfigEntry e : cat.entries()) {
                switch (e) {
                    case Option<?> o -> items.addAll(visibleRows(List.of(o)));
                    case ConfigSection s -> {
                        List<SettingRow> inside = visibleRows(s.options());
                        if (!inside.isEmpty()) items.add(section(cat, s, inside));
                    }
                }
            }
        } else {
            for (ConfigCategory cat : spec.categories()) {
                List<UIComponent> hits = new ArrayList<>();
                for (ConfigEntry e : cat.entries()) {
                    switch (e) {
                        case Option<?> o -> addIfMatches(o, cat.name(), q, hits);
                        case ConfigSection s -> {
                            for (Option<?> o : s.options()) addIfMatches(o, s.name() + " " + cat.name(), q, hits);
                        }
                    }
                }
                if (!hits.isEmpty()) {
                    items.add(Label.muted(cat.name()));
                    items.addAll(hits);
                }
            }
            if (items.isEmpty()) items.add(Label.muted("No settings match \"" + search.getText().trim() + "\""));
        }
        return items;
    }

    /** @param group names of what the option is in: searching for them finds it too */
    private void addIfMatches(Option<?> o, String group, String query, List<UIComponent> hits) {
        String text = (o.name() + " " + o.description() + " " + group).toLowerCase(Locale.ROOT);
        if (visible(o) && text.contains(query)) hits.add(row(o));
    }
}
