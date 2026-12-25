package dev.mwtty.mwui.screen;

import dev.mwtty.mwui.component.button.Button;
import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.component.feedback.Dialog;
import dev.mwtty.mwui.component.input.SearchBar;
import dev.mwtty.mwui.component.layout.Panel;
import dev.mwtty.mwui.component.layout.ScrollPanel;
import dev.mwtty.mwui.component.layout.Sidebar;
import dev.mwtty.mwui.component.layout.Stack;
import dev.mwtty.mwui.config.ConfigCategory;
import dev.mwtty.mwui.config.ConfigManager;
import dev.mwtty.mwui.config.ConfigSpec;
import dev.mwtty.mwui.config.Option;
import dev.mwtty.mwui.core.Deferred;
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
 * option, and Reset all / Discard / Done. Changes apply live; Done (or Esc) saves and closes, Discard puts back
 * the values the screen was opened with and stays open.
 */
public class ConfigScreen extends MWScreen {
    private final ConfigSpec spec;
    private final ConfigManager manager;
    private final Map<Option<?>, Object> snapshot = new HashMap<>();
    /** Most recent value of each option that passed its validator. */
    private final Map<Option<?>, Object> lastValid = new HashMap<>();
    private final Map<Option<?>, SettingRow> rows = new HashMap<>();
    private final Sidebar sidebar;
    private final SearchBar search = new SearchBar();
    private final Stack list = Stack.vertical().gap(8f);
    private final ScrollPanel scrollPanel = new ScrollPanel();
    private final Panel card = new Panel();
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
        sidebar = new Sidebar(names, 0);
        sidebar.getConstraints().setX(new PixelConstraint(0f));
        sidebar.getConstraints().setY(new PixelConstraint(58f));
        card.add(sidebar);

        // right: rows
        ScrollPanel scroll = scrollPanel;
        scroll.getConstraints().setY(new PixelConstraint(30f));
        scroll.getConstraints().setHeight(Sizes.relativeMinus(30f + 44f));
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
        sidebar.getConstraints().setWidth(new PixelConstraint(150f));
        scrollPanel.getConstraints().setX(new PixelConstraint(164f));
        scrollPanel.getConstraints().setWidth(Sizes.relativeMinus(164f));
        root().addChild(new ColumnLayout(card));

        sidebar.selected().onChange(i -> rebuild());
        search.value().onChange(s -> rebuild());
        for (Option<?> o : spec.options()) {
            if (o.hidesWhenDisabled()) o.enabled().onChange(this, (screen, e) -> screen.rebuild());
            if (o.requiresRestart()) o.value().onChange(this, (screen, v) -> screen.updateRestartNote());
        }
        // Filled right now, not at the end of the tick: the scroll area divides by its content height, so an
        // empty list on the first frame gives NaN bounds and Elementa aborts the draw (crashing the game).
        apply(build());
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
    private final class ColumnLayout extends dev.mwtty.mwui.core.MWComponent {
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
            sidebar.getConstraints().setWidth(new PixelConstraint(side));
            scrollPanel.getConstraints().setX(new PixelConstraint(side + 14f));
            scrollPanel.getConstraints().setWidth(Sizes.relativeMinus(side + 14f));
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

    private SettingRow row(Option<?> o) { return rows.computeIfAbsent(o, SettingRow::new); }

    private static boolean visible(Option<?> o) { return !(o.hidesWhenDisabled() && !o.isEnabled()); }

    /** Rows are swapped at the end of the tick: this runs from clicks and typing, mid-event. */
    private void rebuild() {
        List<UIComponent> items = build();
        Deferred.later(() -> apply(items));
    }

    private void apply(List<UIComponent> items) {
        for (UIComponent c : new ArrayList<>(list.getChildren())) list.removeChild(c);
        list.add(items.toArray(new UIComponent[0]));
    }

    private List<UIComponent> build() {
        String q = search.getText().trim().toLowerCase(Locale.ROOT);
        List<UIComponent> items = new ArrayList<>();
        if (q.isEmpty()) {
            ConfigCategory cat = spec.categories().get(Math.max(0, Math.min(sidebar.selected().get(), spec.categories().size() - 1)));
            items.add(Label.heading(cat.name()));
            for (Option<?> o : cat.options()) if (visible(o)) items.add(row(o));
        } else {
            for (ConfigCategory cat : spec.categories()) {
                List<UIComponent> hits = new ArrayList<>();
                for (Option<?> o : cat.options()) {
                    String hay = (o.name() + " " + o.description() + " " + cat.name()).toLowerCase(Locale.ROOT);
                    if (visible(o) && hay.contains(q)) hits.add(row(o));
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
}
