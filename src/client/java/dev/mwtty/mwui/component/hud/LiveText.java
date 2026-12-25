package dev.mwtty.mwui.component.hud;

import dev.mwtty.mwui.component.display.Label;

import java.util.function.Supplier;

/** Text that follows a value of the game: {@code new LiveText(() -> mc.getFps() + " fps")}. */
public class LiveText extends Label {
    private final Live<String> source;

    /** Reads the text every frame. */
    public LiveText(Supplier<String> text) { this(text, 0f); }

    /** Reads the text every {@code seconds}, for values that change too fast to be read or are slow to compute. */
    public LiveText(Supplier<String> text, float seconds) {
        super("");
        source = new Live<>(text, "", seconds);
    }

    @Override
    protected void onFrame() {
        super.onFrame();
        if (source.poll()) setText(source.get());
    }
}
