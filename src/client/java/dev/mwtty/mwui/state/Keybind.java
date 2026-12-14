package dev.mwtty.mwui.state;

import gg.essential.universal.UKeyboard;

import java.util.ArrayList;
import java.util.List;

/** A key or mouse button plus modifiers. {@link #NONE} means unbound. Key codes are UniversalCraft's {@link UKeyboard} codes. */
public record Keybind(Kind kind, int code, boolean ctrl, boolean shift, boolean alt) {
    public enum Kind { NONE, KEY, MOUSE }

    public static final Keybind NONE = new Keybind(Kind.NONE, 0, false, false, false);

    public static Keybind key(int code, boolean ctrl, boolean shift, boolean alt) {
        return new Keybind(Kind.KEY, code, ctrl, shift, alt);
    }

    public static Keybind mouse(int button, boolean ctrl, boolean shift, boolean alt) {
        return new Keybind(Kind.MOUSE, button, ctrl, shift, alt);
    }

    public boolean isBound() { return kind != Kind.NONE; }

    /** Human readable, e.g. "Ctrl + Shift + K" or "Middle Click". */
    public String displayName() {
        if (kind == Kind.NONE) return "Not bound";
        List<String> parts = new ArrayList<>();
        if (ctrl) parts.add("Ctrl");
        if (shift) parts.add("Shift");
        if (alt) parts.add("Alt");
        if (kind == Kind.MOUSE) {
            parts.add(switch (code) {
                case 0 -> "Left Click";
                case 1 -> "Right Click";
                case 2 -> "Middle Click";
                default -> "Mouse " + (code + 1);
            });
        } else {
            String name = UKeyboard.getKeyName(code);
            parts.add(name == null || name.isEmpty() ? "Key " + code : name);
        }
        return String.join(" + ", parts);
    }
}
