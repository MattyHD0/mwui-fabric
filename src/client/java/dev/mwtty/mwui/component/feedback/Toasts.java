package dev.mwtty.mwui.component.feedback;

import dev.mwtty.mwui.core.Deferred;
import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.core.Overlays;
import dev.mwtty.mwui.core.ThemeRoot;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.constraints.PixelConstraint;

import java.util.ArrayList;
import java.util.List;

/** Shows toasts stacked in the bottom-right corner of the owner's ThemeRoot. */
public final class Toasts {
    private Toasts() {}

    public static void show(UIComponent owner, String message, Toast.Type type) { show(owner, message, type, 3f); }

    public static void show(UIComponent owner, String message, Toast.Type type, float seconds) {
        ThemeRoot host = Overlays.host(owner);
        long expires = System.nanoTime() + (long) (seconds * 1_000_000_000L);
        // Deferred: this is usually called from a click, while Elementa iterates the host's children.
        Deferred.later(() -> {
            Layer layer = null;
            for (UIComponent child : host.getChildren()) {
                if (child instanceof Layer l) layer = l;
            }
            if (layer == null) {
                layer = new Layer(host);
                host.addChild(layer);
            }
            Toast toast = new Toast(message, type);
            toast.show(owner);
            layer.add(toast, expires);
        });
    }

    /** Invisible 0x0 helper that expires toasts and keeps them stacked. */
    private static final class Layer extends MWComponent {
        private static final float MARGIN = 12f, GAP = 6f;

        private static final class Entry {
            final Toast toast;
            final long expires;
            float shownY = Float.NaN; // where the toast is drawn; eases towards its slot

            Entry(Toast toast, long expires) {
                this.toast = toast;
                this.expires = expires;
            }

            Toast toast() { return toast; }
            long expires() { return expires; }
        }

        private long lastFrame;

        private final ThemeRoot host;
        private final List<Entry> entries = new ArrayList<>();

        Layer(ThemeRoot host) {
            this.host = host;
            getConstraints().setX(new PixelConstraint(0f));
            getConstraints().setY(new PixelConstraint(0f));
            getConstraints().setWidth(new PixelConstraint(0f));
            getConstraints().setHeight(new PixelConstraint(0f));
        }

        void add(Toast toast, long expires) { entries.add(new Entry(toast, expires)); }

        @Override
        protected void onFrame() {
            long now = System.nanoTime();
            entries.removeIf(e -> {
                boolean done = !e.toast().isOpen() || now >= e.expires();
                if (done) e.toast().close();
                return done;
            });
            // exponential ease (about 120 ms to settle) so neighbours glide instead of jumping when a toast comes or goes
            float dt = lastFrame == 0L ? 0f : (now - lastFrame) / 1_000_000_000f;
            lastFrame = now;
            float follow = 1f - (float) Math.exp(-dt * 25f);
            float y = host.getHeight() - MARGIN;
            for (int i = entries.size() - 1; i >= 0; i--) {
                Entry e = entries.get(i);
                Toast t = e.toast();
                y -= t.getHeight();
                e.shownY = Float.isNaN(e.shownY) ? y : e.shownY + (y - e.shownY) * follow;
                if (Math.abs(y - e.shownY) < 0.25f) e.shownY = y;
                t.moveTo(host.getWidth() - t.getWidth() - MARGIN, e.shownY);
                y -= GAP;
            }
        }
    }
}
