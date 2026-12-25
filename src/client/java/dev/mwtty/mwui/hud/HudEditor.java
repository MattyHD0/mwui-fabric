package dev.mwtty.mwui.hud;

import dev.mwtty.mwui.component.button.Button;
import dev.mwtty.mwui.component.display.Icon;
import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.component.layout.Panel;
import dev.mwtty.mwui.component.layout.Stack;
import dev.mwtty.mwui.component.slider.Slider;
import dev.mwtty.mwui.component.toggle.Toggle;
import dev.mwtty.mwui.core.Deferred;
import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.core.Sizes;
import dev.mwtty.mwui.screen.MWScreen;
import dev.mwtty.mwui.theme.Colors;
import dev.mwtty.mwui.theme.Theme;
import dev.mwtty.mwui.theme.Tokens;
import gg.essential.elementa.components.UIContainer;
import gg.essential.elementa.constraints.CenterConstraint;
import gg.essential.elementa.constraints.PixelConstraint;
import gg.essential.elementa.constraints.RelativeConstraint;
import gg.essential.elementa.renderer.ElementaExtractor;
import gg.essential.universal.UKeyboard;
import gg.essential.universal.UMouse;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

import java.awt.Color;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * Moves, resizes and hides the elements of one {@link ModHud} over the running game. The live overlay is drawn
 * underneath, and this screen only adds the outlines and controls. Changes are saved however it closes.
 */
final class HudEditor extends MWScreen {
    /** Smallest area that can be grabbed, for elements that are empty right now. */
    private static final float MIN_GRAB = 12f;
    private static final int MAX_UNDO = 100;

    private final ModHud hud;
    private final Canvas canvas = new Canvas();
    private final Tools tools;
    private final Gear gear = new Gear();
    private final Deque<Map<HudWidget, HudWidget.State>> undo = new ArrayDeque<>();
    /** In the order they were picked: the last one gives the panel its values. */
    private final LinkedHashSet<HudWidget> selection = new LinkedHashSet<>();

    HudEditor(ModHud hud, Screen parent) {
        super(hud.theme(), parent, false);
        this.hud = hud;
        tools = new Tools(); // reads hud
        root().addChild(canvas);
        root().addChild(gear);
        tools.sync();
    }

    private boolean toolsOpen() { return tools.getHasParent() && root().getChildren().contains(tools); }

    private void toggleTools() {
        Deferred.later(() -> { // children cannot change during a click
            if (toolsOpen()) root().removeChild(tools);
            else root().addChild(tools);
            gear.variant(toolsOpen() ? Button.Variant.PRIMARY : Button.Variant.SECONDARY).refresh(true);
        });
    }

    ModHud hud() { return hud; }

    /** Runs before the screen itself is drawn. */
    void drawHud(GuiGraphicsExtractor graphics) {
        Color shade = Minecraft.getInstance().level != null
            ? Colors.rgba(0x000000, 0.35f) : root().getEffectiveTheme().get(Tokens.BACKGROUND);
        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), shade.getRGB());
        try {
            hud.draw(graphics, true);
        } catch (RuntimeException e) {
            ModHud.LOG.error("Could not draw the HUD of {} in its editor", hud.modId(), e);
            close();
        }
    }

    @Override
    public void onScreenClose() {
        hud.saveLayout();
        super.onScreenClose();
    }

    // ---- editing ----

    private void select(HudWidget w) {
        selection.clear();
        if (w != null) selection.add(w);
        tools.sync();
    }

    private void toggle(HudWidget w) {
        if (!selection.remove(w)) selection.add(w);
        tools.sync();
    }

    /** Selects {@code w}, with the rest of the selection if it was already part of it. */
    private void grab(HudWidget w) {
        if (selection.remove(w)) selection.add(w);
        else {
            selection.clear();
            selection.add(w);
        }
        tools.sync();
    }

    private HudWidget primary() { return selection.isEmpty() ? null : selection.getLast(); }

    private List<HudWidget> editable() {
        List<HudWidget> out = new ArrayList<>();
        for (HudWidget w : hud.widgets()) if (w.isMovable() && !w.hasFailed()) out.add(w);
        return out;
    }

    /** What can be seen and picked: hidden elements only while the player wants to see them. */
    private List<HudWidget> pickable() {
        List<HudWidget> out = editable();
        if (!hud.showsHidden()) out.removeIf(HudWidget::isHidden);
        return out;
    }

    /** Remembers the layout before a change. Changes in one gesture (a drag, a slider) are undone together. */
    private void checkpoint() {
        Map<HudWidget, HudWidget.State> now = new LinkedHashMap<>();
        for (HudWidget w : editable()) now.put(w, w.state());
        if (now.equals(undo.peekLast())) return;
        undo.addLast(now);
        if (undo.size() > MAX_UNDO) undo.removeFirst();
    }

    private void undo() {
        while (!undo.isEmpty()) {
            Map<HudWidget, HudWidget.State> before = undo.removeLast();
            boolean changed = before.entrySet().stream().anyMatch(e -> !e.getKey().state().equals(e.getValue()));
            if (!changed) continue;
            before.forEach(HudWidget::restore);
            tools.sync();
            return;
        }
    }

    private List<HudGroup.Box> boxes() {
        List<HudGroup.Box> out = new ArrayList<>();
        for (HudWidget w : selection) out.add(w.box(root().getWidth(), root().getHeight()));
        return out;
    }

    private void place(List<HudGroup.Box> boxes) {
        int i = 0;
        for (HudWidget w : selection) w.place(boxes.get(i++).placement(root().getWidth(), root().getHeight()));
    }

    private void moveSelection(float left, float top) {
        place(HudGroup.moveTo(boxes(), left, top, root().getWidth(), root().getHeight()));
    }

    /** Gives {@code w} that scale, and changes the rest of the selection in the same proportion. */
    private void resizeSelection(HudWidget w, float scale) {
        if (selection.size() == 1) w.place(w.placement().withScale(scale)); // keeps its distance to the anchor
        else place(HudGroup.resize(boxes(), scale / w.placement().scale(), root().getWidth(), root().getHeight()));
    }

    @Override
    public void onKeyPressed(int keyCode, char typedChar, UKeyboard.Modifiers modifiers) {
        if (keyCode == UKeyboard.KEY_Z && modifiers != null && modifiers.isCtrl()) {
            undo();
            return;
        }
        if (keyCode == UKeyboard.KEY_A && modifiers != null && modifiers.isCtrl()) {
            selection.addAll(pickable());
            tools.sync();
            return;
        }
        int dx = keyCode == UKeyboard.KEY_LEFT ? -1 : keyCode == UKeyboard.KEY_RIGHT ? 1 : 0;
        int dy = keyCode == UKeyboard.KEY_UP ? -1 : keyCode == UKeyboard.KEY_DOWN ? 1 : 0;
        MWComponent focused = root().getFocusManager().getFocused();
        // with a control of the panel focused the arrows are for it
        if ((dx != 0 || dy != 0) && !selection.isEmpty() && (focused == null || focused == gear)) {
            int step = modifiers != null && modifiers.isShift() ? 10 : 1;
            checkpoint();
            HudGroup.Box all = HudGroup.bounds(boxes());
            moveSelection(all.left() + dx * step, all.top() + dy * step);
            return;
        }
        super.onKeyPressed(keyCode, typedChar, modifiers);
    }

    /** Full-screen surface with the outlines. Everything is drawn and hit-tested here, from the elements' real bounds. */
    private final class Canvas extends MWComponent {
        private final Tag tag = new Tag();
        private HudWidget hovered, dragged;
        private float grabX, grabY;
        private boolean moved;
        /** Corner where a selection rectangle started, and what was selected before it. */
        private float fromX = Float.NaN, fromY;
        private List<HudWidget> before = List.of();
        /** What the wheel is resizing, and where: it may shrink away from under a mouse that has not moved. */
        private HudWidget wheeled;
        private float wheelX, wheelY;
        private float guideX = Float.NaN, guideY = Float.NaN;
        private Color accent = Color.WHITE, idle = Color.WHITE;

        Canvas() {
            getConstraints().setX(new PixelConstraint(0f));
            getConstraints().setY(new PixelConstraint(0f));
            getConstraints().setWidth(new RelativeConstraint(1f));
            getConstraints().setHeight(new RelativeConstraint(1f));
            addChild(tag);
            onMouseClickConsumer(e -> {
                root().getFocusManager().clear();
                boolean add = UKeyboard.isCtrlKeyDown();
                HudWidget w = add ? at(mouseX(), mouseY()) : target();
                moved = false;
                if (w == null) {
                    if (!add) select(null);
                    if (e.getMouseButton() != 0) return;
                    before = List.copyOf(selection);
                    fromX = mouseX();
                    fromY = mouseY();
                    return;
                }
                if (add) {
                    toggle(w);
                    return;
                }
                grab(w);
                if (e.getMouseButton() != 0) return;
                dragged = w;
                HudGroup.Box all = HudGroup.bounds(boxes());
                grabX = mouseX() - all.left();
                grabY = mouseY() - all.top();
            });
            onMouseReleaseRunnable(() -> {
                if (dragged != null && !moved) select(at(mouseX(), mouseY())); // a plain click picks the one on top
                dragged = null;
                fromX = Float.NaN;
                guideX = guideY = Float.NaN;
            });
            onMouseScrollConsumer(e -> {
                boolean same = selection.contains(wheeled) && mouseX() == wheelX && mouseY() == wheelY;
                HudWidget w = same ? wheeled : target();
                if (w == null || e.getDelta() == 0d) return;
                wheeled = w;
                wheelX = mouseX();
                wheelY = mouseY();
                grab(w);
                checkpoint();
                resizeSelection(w, Math.round((w.placement().scale() + Math.signum((float) e.getDelta()) * 0.05f) * 20f) / 20f);
                tools.sync();
            });
        }

        boolean isDragging() { return (dragged != null || !Float.isNaN(fromX)) && moved; }

        private float mouseX() { return (float) UMouse.Scaled.getX(); }

        private float mouseY() { return (float) UMouse.Scaled.getY(); }

        /** left, top, right, bottom of the area that grabs {@code w}. */
        private float[] area(HudWidget w) {
            float gx = Math.max(0f, MIN_GRAB - w.width()) / 2f, gy = Math.max(0f, MIN_GRAB - w.height()) / 2f;
            return new float[] {w.left() - gx, w.top() - gy, w.left() + w.width() + gx, w.top() + w.height() + gy};
        }

        /** What a drag or the wheel acts on: where elements overlap, a selected one before the one on top. */
        private HudWidget target() {
            float x = mouseX(), y = mouseY();
            List<HudWidget> pickable = pickable();
            for (HudWidget w : selection.reversed()) if (pickable.contains(w) && inside(w, x, y)) return w;
            return at(x, y);
        }

        private boolean inside(HudWidget w, float x, float y) {
            float[] a = area(w);
            return x >= a[0] && x < a[2] && y >= a[1] && y < a[3];
        }

        private HudWidget at(float x, float y) {
            for (HudWidget w : pickable().reversed()) if (inside(w, x, y)) return w;
            return null;
        }

        @Override
        protected void restyle(Theme t, boolean animate) {
            accent = t.get(Tokens.PRIMARY);
            idle = Colors.alpha(Color.WHITE, 0.45f);
        }

        @Override
        protected void onFrame() {
            hovered = isHovering() ? target() : null;
            if (dragged != null) drag();
            if (!Float.isNaN(fromX)) selectInside();
            tag.show(dragged != null ? dragged : hovered != null ? hovered : primary());
        }

        private void selectInside() {
            float x = mouseX(), y = mouseY();
            if (!moved && Math.abs(x - fromX) < 2f && Math.abs(y - fromY) < 2f) return;
            moved = true;
            LinkedHashSet<HudWidget> now = new LinkedHashSet<>(before);
            for (HudWidget w : pickable()) {
                float[] a = area(w);
                if (a[0] < Math.max(x, fromX) && a[2] > Math.min(x, fromX) && a[1] < Math.max(y, fromY) && a[3] > Math.min(y, fromY)) now.add(w);
            }
            if (now.equals(selection)) return;
            selection.clear();
            selection.addAll(now);
            tools.sync();
        }

        private void drag() {
            HudGroup.Box all = HudGroup.bounds(boxes());
            float x = mouseX() - grabX, y = mouseY() - grabY;
            if (!moved) {
                if (Math.abs(x - all.left()) < 2f && Math.abs(y - all.top()) < 2f) return; // just a click
                moved = true;
                checkpoint();
            }
            guideX = guideY = Float.NaN;
            if (!UKeyboard.isShiftKeyDown()) {
                List<float[]> xs = new ArrayList<>(), ys = new ArrayList<>();
                for (HudWidget o : editable()) {
                    if (selection.contains(o) || o.isHidden() || o.width() <= 0f) continue;
                    xs.add(new float[] {o.left(), o.left() + o.width()});
                    ys.add(new float[] {o.top(), o.top() + o.height()});
                }
                HudSnap.Result sx = HudSnap.snap(x, all.width(), getWidth(), xs);
                HudSnap.Result sy = HudSnap.snap(y, all.height(), getHeight(), ys);
                x = sx.at();
                y = sy.at();
                guideX = sx.guide();
                guideY = sy.guide();
            }
            moveSelection(x, y);
        }

        @Override
        public void extractComponent(ElementaExtractor ex) {
            super.extractComponent(ex);
            float s = ex.getGuiScale();
            int line = Math.max(1, Math.round(s / 2f));
            for (HudWidget w : pickable()) {
                float[] a = area(w);
                int l = Math.round(a[0] * s), t = Math.round(a[1] * s), r = Math.round(a[2] * s), b = Math.round(a[3] * s);
                if (w.isHidden()) ex.fill(l, t, r, b, Colors.rgba(0x000000, 0.65f));
                boolean active = selection.contains(w) || w == hovered || w == dragged;
                if (active) ex.fill(l, t, r, b, Colors.alpha(accent, 0.12f));
                Color c = active ? accent : idle;
                outline(ex, l, t, r, b, selection.contains(w) ? line * 2 : line, c);
            }
            if (selection.size() > 1) {
                HudGroup.Box all = HudGroup.bounds(boxes());
                int gap = line * 4;
                outline(ex, Math.round(all.left() * s) - gap, Math.round(all.top() * s) - gap,
                    Math.round(all.right() * s) + gap, Math.round(all.bottom() * s) + gap, line, Colors.alpha(accent, 0.6f));
            }
            if (!Float.isNaN(fromX) && moved) {
                int l = Math.round(Math.min(fromX, mouseX()) * s), r = Math.round(Math.max(fromX, mouseX()) * s);
                int t = Math.round(Math.min(fromY, mouseY()) * s), b = Math.round(Math.max(fromY, mouseY()) * s);
                if (l < r && t < b) ex.fill(l, t, r, b, Colors.alpha(accent, 0.15f));
                outline(ex, l, t, r, b, line, accent);
            }
            int w = Math.round(getWidth() * s), h = Math.round(getHeight() * s);
            if (!Float.isNaN(guideX)) {
                int x = Math.min(w - line, Math.round(guideX * s));
                ex.fill(x, 0, x + line, h, accent);
            }
            if (!Float.isNaN(guideY)) {
                int y = Math.min(h - line, Math.round(guideY * s));
                ex.fill(0, y, w, y + line, accent);
            }
        }

        /** A frame {@code n} pixels thick around a box. */
        private static void outline(ElementaExtractor ex, int l, int t, int r, int b, int n, Color c) {
            ex.fill(l - n, t - n, r + n, t, c);
            ex.fill(l - n, b, r + n, b + n, c);
            if (t >= b) return;
            ex.fill(l - n, t, l, b, c);
            ex.fill(r, t, r + n, b, c);
        }
    }

    /** Name and scale next to the element being pointed at. */
    private final class Tag extends dev.mwtty.mwui.core.RoundedBox {
        private final Label label = new Label("");
        private String text = "";

        Tag() {
            radiusToken(Tokens.RADIUS_SM);
            label.getConstraints().setX(new CenterConstraint());
            label.getConstraints().setY(new CenterConstraint());
            content().addChild(label);
            getConstraints().setHeight(new PixelConstraint(14f));
            getConstraints().setWidth(new PixelConstraint(0f));
            getConstraints().setX(new PixelConstraint(-100f));
        }

        void show(HudWidget w) {
            if (w == null) {
                getConstraints().setX(new PixelConstraint(-1000f));
                return;
            }
            String next = w.title() + (w.placement().scale() != 1f ? "  " + Math.round(w.placement().scale() * 100f) + "%" : "")
                + (w.isHidden() ? "  (hidden)" : "");
            if (!next.equals(text)) label.setText(text = next);
            float width = label.getWidth() + 10f, screenW = root().getWidth();
            float y = w.top() - 14f - 4f;
            if (y < 0f) y = w.top() + w.height() + 4f;
            getConstraints().setWidth(new PixelConstraint(width));
            getConstraints().setX(new PixelConstraint(Math.max(2f, Math.min(w.left(), screenW - width - 2f))));
            getConstraints().setY(new PixelConstraint(y));
        }
    }

    /** Opens and closes the panel, from the bottom right corner. */
    private final class Gear extends Button {
        static final float SIZE = 25f, MARGIN = 8f;

        Gear() {
            super("", Variant.SECONDARY);
            shadow(true);
            width(new PixelConstraint(SIZE));
            Icon icon = new Icon(Icon.Glyph.GEAR, 15f);
            icon.getConstraints().setX(new CenterConstraint());
            icon.getConstraints().setY(new CenterConstraint());
            content().addChild(icon);
            getConstraints().setX(new PixelConstraint(MARGIN, true, false));
            onClick(HudEditor.this::toggleTools);
        }

        @Override
        protected void onFrame() {
            super.onFrame();
            getConstraints().setHeight(new PixelConstraint(SIZE));
            // out of the way during a drag
            getConstraints().setY(new PixelConstraint(canvas.isDragging() ? -50f : MARGIN, !canvas.isDragging(), false));
        }
    }

    /** Controls for the selected elements, above the gear. Moves to the top when it would cover them. */
    private final class Tools extends Panel {
        private static final float WIDTH = 270f, MARGIN = Gear.MARGIN;

        private final Label title = new Label("");
        private final Toggle visible = new Toggle(true);
        private final Toggle showHidden = new Toggle(hud.showsHidden());
        private final Slider scale = new Slider(HudPlacement.MIN_SCALE * 100, HudPlacement.MAX_SCALE * 100, 100, 5).showValue();
        private final Button reset = new Button("Reset", Button.Variant.OUTLINE).size(Button.Size.SM);
        private boolean syncing, atTop;
        private boolean scaleHeld;

        Tools() {
            shadow(true);
            padding(Tokens.SPACING_MD);
            autoHeight();
            getConstraints().setX(new PixelConstraint(MARGIN, true, false));
            getConstraints().setWidth(new PixelConstraint(WIDTH));

            Stack visibility = Stack.horizontal().gap(6f).add(Label.muted("Visible"), visible);
            visibility.getConstraints().setX(new PixelConstraint(0f, true, false));
            UIContainer first = row(20f);
            title.getConstraints().setY(new CenterConstraint());
            visibility.getConstraints().setY(new CenterConstraint());
            first.addChild(title);
            first.addChild(visibility);

            UIContainer second = row(20f);
            Label scaleName = Label.muted("Size %");
            scaleName.getConstraints().setY(new CenterConstraint());
            scale.getConstraints().setX(new PixelConstraint(44f));
            scale.getConstraints().setY(new CenterConstraint());
            scale.getConstraints().setWidth(Sizes.relativeMinus(44f));
            second.addChild(scaleName);
            second.addChild(scale);

            Button resetAll = new Button("Reset all", Button.Variant.GHOST).size(Button.Size.SM).onClick(() -> {
                checkpoint();
                editable().forEach(HudWidget::resetLayout);
                sync();
            });
            Button done = new Button("Done", Button.Variant.PRIMARY).size(Button.Size.SM).onClick(HudEditor.this::close);
            reset.onClick(() -> {
                if (selection.isEmpty()) return;
                checkpoint();
                selection.forEach(HudWidget::resetLayout);
                sync();
            });
            Stack left = Stack.horizontal().gap(6f).add(reset, resetAll);
            done.getConstraints().setX(new PixelConstraint(0f, true, false));
            UIContainer third = row(18f);
            third.addChild(left);
            third.addChild(done);

            UIContainer hiddenRow = row(20f);
            Label hiddenName = Label.muted("Show hidden elements");
            hiddenName.getConstraints().setY(new CenterConstraint());
            showHidden.getConstraints().setX(new PixelConstraint(0f, true, false));
            showHidden.getConstraints().setY(new CenterConstraint());
            hiddenRow.addChild(hiddenName);
            hiddenRow.addChild(showHidden);

            add(Stack.vertical().gap(6f).add(first, second, hiddenRow, third));

            showHidden.value().onChange(show -> {
                hud.showHidden(show);
                sync();
            });

            visible.value().onChange(on -> {
                if (syncing || selection.isEmpty()) return;
                checkpoint();
                selection.forEach(w -> w.setHidden(!on));
                sync();
            });
            scale.value().onChange(v -> {
                if (syncing || selection.isEmpty()) return;
                if (!scaleHeld) checkpoint();
                scaleHeld = true;
                resizeSelection(primary(), (float) (v / 100d));
                reset.setDisabled(false);
            });
        }

        private static UIContainer row(float height) {
            UIContainer row = new UIContainer();
            row.getConstraints().setWidth(new RelativeConstraint(1f));
            row.getConstraints().setHeight(new PixelConstraint(height));
            return row;
        }

        void sync() {
            syncing = true;
            selection.retainAll(pickable());
            HudWidget w = primary();
            title.setText(w == null ? "Drag an element to move it" : selection.size() > 1 ? selection.size() + " elements selected" : w.title());
            visible.value().set(selection.stream().noneMatch(HudWidget::isHidden));
            scale.value().set((double) Math.round(w != null ? w.placement().scale() * 100f : 100f));
            visible.setDisabled(w == null);
            scale.setDisabled(w == null);
            reset.setDisabled(selection.stream().allMatch(x -> x.state().equals(new HudWidget.State(null, false))));
            syncing = false;
        }

        @Override
        protected void onFrame() {
            super.onFrame();
            if (scaleHeld && !mouseDown()) {
                scaleHeld = false;
                sync(); // a group may have stopped before the slider did
            }
            float h = getHeight(), screenH = HudEditor.this.root().getHeight(), screenW = HudEditor.this.root().getWidth();
            float l = screenW - WIDTH - MARGIN, bottomY = screenH - MARGIN - Gear.SIZE - 6f - h;
            HudGroup.Box all = selection.isEmpty() ? null : HudGroup.bounds(boxes());
            if (all != null && all.left() < l + WIDTH && all.right() > l) {
                boolean hitsTop = all.top() < MARGIN + h + 4f, hitsBottom = all.bottom() > bottomY - 4f;
                if (hitsBottom && !hitsTop) atTop = true;
                else if (hitsTop && !hitsBottom) atTop = false;
            }
            // out of the way during a drag
            getConstraints().setY(new PixelConstraint(canvas.isDragging() ? screenH + 50f : atTop ? MARGIN : bottomY));
        }

        private boolean mouseDown() { return Minecraft.getInstance().mouseHandler.isLeftPressed(); }
    }
}
