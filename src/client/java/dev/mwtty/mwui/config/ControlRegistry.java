package dev.mwtty.mwui.config;

import dev.mwtty.mwui.component.color.ColorSwatch;
import dev.mwtty.mwui.component.input.KeybindInput;
import dev.mwtty.mwui.component.input.NumberInput;
import dev.mwtty.mwui.component.input.TextInput;
import dev.mwtty.mwui.component.select.Dropdown;
import dev.mwtty.mwui.component.select.ListEditor;
import dev.mwtty.mwui.component.slider.RangeSlider;
import dev.mwtty.mwui.component.slider.Slider;
import dev.mwtty.mwui.component.toggle.Toggle;
import dev.mwtty.mwui.core.MWComponent;
import dev.mwtty.mwui.state.Keybind;
import dev.mwtty.mwui.state.Observable;
import dev.mwtty.mwui.state.Range;
import gg.essential.elementa.constraints.PixelConstraint;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Turns an {@link Option} into the component that edits it. The component is two-way bound to the option
 * (edits go through the option's sanitizer) and is disabled while the option's dependencies are not met.
 * Register your own {@link Factory} for custom types; later registrations win. Options outlive the components made
 * for them, so a custom component must listen to its option with {@link Observable#onChange(Object,
 * java.util.function.BiConsumer)}, or it is never freed.
 */
public final class ControlRegistry {
    public interface Factory {
        boolean supports(Option<?> option);
        MWComponent create(Option<?> option);
    }

    private static final List<Factory> FACTORIES = new ArrayList<>();

    static {
        add("toggle", o -> {
            Toggle t = new Toggle((Boolean) o.get());
            bindSame(o, t.value());
            return t;
        });
        add("slider", o -> {
            Slider s = new Slider(num(o, "min", 0), num(o, "max", 1), number(o), num(o, "step", 1)).showValue();
            s.getConstraints().setWidth(new PixelConstraint(180f));
            bind(o, s.value(), v -> ((Number) v).doubleValue(), d -> fromDouble(o, d));
            return s;
        });
        add("number", o -> {
            NumberInput n = new NumberInput(num(o, "min", 0), num(o, "max", 1), number(o), num(o, "step", 1));
            n.getConstraints().setWidth(new PixelConstraint(110f));
            bind(o, n.value(), v -> ((Number) v).doubleValue(), d -> fromDouble(o, d));
            return n;
        });
        add("text", o -> {
            TextInput t = new TextInput();
            int max = o.metaOr("maxLength", -1);
            if (max >= 0) t.maxLength(max);
            t.setText((String) o.get());
            t.validator(v -> o.validate(v));
            t.getConstraints().setWidth(new PixelConstraint(180f));
            bindSame(o, t.value());
            return t;
        });
        add("dropdown", o -> {
            List<String> choices = o.metaOr("choices", List.<String>of());
            Dropdown<String> d = new Dropdown<>(choices, (String) o.get());
            bindSame(o, d.value());
            return d;
        });
        add("enum", o -> enumDropdown(o));
        add("color", o -> {
            ColorSwatch s = new ColorSwatch((Color) o.get(), o.metaOr("alpha", true));
            bindSame(o, s.value());
            return s;
        });
        add("keybind", o -> {
            KeybindInput k = new KeybindInput((Keybind) o.get());
            bindSame(o, k.value());
            return k;
        });
        add("list", o -> {
            @SuppressWarnings("unchecked") List<String> start = (List<String>) o.get();
            ListEditor l = new ListEditor(start);
            bindSame(o, l.value());
            return l;
        });
        add("range", o -> {
            Range r = (Range) o.get();
            RangeSlider s = new RangeSlider(num(o, "min", 0), num(o, "max", 1), r.low(), r.high(), num(o, "step", 1)).showValue();
            s.getConstraints().setWidth(new PixelConstraint(180f));
            bindSame(o, s.value());
            return s;
        });
    }

    private ControlRegistry() {}

    /** Custom controls take precedence over the built-in ones. */
    public static void register(Factory factory) { FACTORIES.add(0, factory); }

    public static MWComponent create(Option<?> option) {
        for (Factory f : FACTORIES) {
            if (f.supports(option)) return f.create(option);
        }
        throw new IllegalArgumentException("No control for option '" + option.id() + "' of type " + option.type());
    }

    // ---- helpers ----

    private interface Builder { MWComponent build(Option<Object> option); }

    @SuppressWarnings("unchecked")
    private static void add(String control, Builder b) {
        FACTORIES.add(new Factory() {
            @Override public boolean supports(Option<?> o) { return control.equals(controlOf(o)); }
            @Override public MWComponent create(Option<?> o) {
                MWComponent c = b.build((Option<Object>) o);
                o.enabled().onChange(c, (control, e) -> control.setDisabled(!e));
                c.setDisabled(!o.isEnabled());
                return c;
            }
        });
    }

    /** The "control" hint, or one inferred from the value type for options built by hand. */
    static String controlOf(Option<?> o) {
        String hint = o.metaOr("control", (String) null);
        if (hint != null) return hint;
        Object t = o.type();
        if (t == Boolean.class) return "toggle";
        if (t == String.class) return "text";
        if (t == Integer.class || t == Float.class || t == Double.class) return "number";
        if (t == Color.class) return "color";
        if (t == Keybind.class) return "keybind";
        if (t == Range.class) return "range";
        if (t instanceof Class<?> c && c.isEnum()) return "enum";
        return null;
    }

    private static <C> void bind(Option<Object> o, Observable<C> comp, Function<Object, C> to, Function<C, Object> from) {
        comp.set(to.apply(o.get()));
        // weak: the option outlives the component, which owns comp
        o.value().onChange(comp, (target, v) -> target.set(to.apply(v)));
        comp.onChange(c -> o.set(from.apply(c)));
    }

    /** The component's value type is the option's value type. */
    @SuppressWarnings("unchecked")
    private static <C> void bindSame(Option<Object> o, Observable<C> comp) {
        bind(o, comp, v -> (C) v, c -> c);
    }

    private static double num(Option<?> o, String key, double fallback) { return o.<Number>metaOr(key, fallback).doubleValue(); }

    private static double number(Option<?> o) { return ((Number) o.get()).doubleValue(); }

    private static Object fromDouble(Option<?> o, double d) {
        Object t = o.type();
        if (t == Integer.class) return (int) Math.round(d);
        if (t == Float.class) return (float) d;
        return d;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static MWComponent enumDropdown(Option<Object> o) {
        Class<Enum> type = (Class<Enum>) o.type();
        Dropdown<Enum> d = new Dropdown<>(List.of(type.getEnumConstants()), (Enum) o.get());
        bind(o, d.value(), v -> (Enum) v, v -> v);
        return d;
    }
}
