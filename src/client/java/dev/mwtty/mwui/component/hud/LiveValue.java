package dev.mwtty.mwui.component.hud;

import dev.mwtty.mwui.component.display.Label;
import dev.mwtty.mwui.component.layout.Stack;

import java.util.function.Supplier;

/** A muted name followed by a value that updates itself: {@code new LiveValue("FPS", () -> "" + mc.getFps())}. */
public class LiveValue extends Stack {
    private final Label name;
    private final LiveText value;

    public LiveValue(String name, Supplier<String> value) { this(name, value, 0f); }

    /** Reads the value every {@code seconds}. */
    public LiveValue(String name, Supplier<String> value, float seconds) {
        super(Direction.HORIZONTAL);
        gap(5f);
        add(this.name = Label.muted(name), this.value = new LiveText(value, seconds));
    }

    /** For text drawn straight over the world. */
    public LiveValue shadow(boolean shadow) {
        name.shadow(shadow);
        value.shadow(shadow);
        return this;
    }

    public Label name() { return name; }

    public LiveText value() { return value; }
}
