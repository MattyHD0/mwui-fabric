package dev.mwtty.mwui.test;

import gg.essential.elementa.UIComponent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Debug helper: writes the component tree with resolved geometry to a text file. */
final class LayoutDump {
    private LayoutDump() {}

    static void write(UIComponent root, Path file) {
        StringBuilder sb = new StringBuilder();
        dump(root, 0, sb);
        try {
            Files.writeString(file, sb.toString());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static void dump(UIComponent c, int depth, StringBuilder sb) {
        sb.append("  ".repeat(depth)).append(c.getClass().getSimpleName())
            .append(String.format(" x=%.1f y=%.1f w=%.1f h=%.1f%n", c.getLeft(), c.getTop(), c.getWidth(), c.getHeight()));
        for (UIComponent child : c.getChildren()) dump(child, depth + 1, sb);
    }
}
