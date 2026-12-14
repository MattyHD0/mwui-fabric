package dev.mwtty.mwui.config;

import dev.mwtty.mwui.config.annotations.*;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/**
 * Builds a {@link ConfigSpec} from an annotated object. Fields with an option annotation
 * ({@link Toggle}, {@link Slider}, ...) become options of the "General" category; a field whose type (or the
 * field itself) is annotated {@link Category} contributes that object's annotated fields as a category.
 * The field's current value is the default, and the field is updated whenever the option changes.
 */
public final class ConfigScanner {
    private ConfigScanner() {}

    private record Pending(Option<?> option, String target, String is) {}

    public static ConfigSpec of(String modId, Object root) {
        ConfigSpec spec = ConfigSpec.create(modId);
        List<Pending> pending = new ArrayList<>();
        ConfigCategory general = null;
        for (Field f : fields(root)) {
            Category cat = f.getAnnotation(Category.class);
            if (cat == null) cat = f.getType().getAnnotation(Category.class);
            if (cat != null && !isOption(f)) {
                scan(get(f, root), spec.category(cat.value()), pending);
            } else if (isOption(f)) {
                if (general == null) general = spec.category("General");
                add(f, root, general, pending);
            }
        }
        for (Pending p : pending) link(spec, p);
        return spec;
    }

    private static void scan(Object owner, ConfigCategory category, List<Pending> pending) {
        if (owner == null) throw new IllegalStateException("Category object is null: initialise the field (e.g. = new General())");
        for (Field f : fields(owner)) if (isOption(f)) add(f, owner, category, pending);
    }

    private static List<Field> fields(Object o) {
        List<Field> out = new ArrayList<>();
        for (Field f : o.getClass().getDeclaredFields()) {
            if (!Modifier.isStatic(f.getModifiers()) && !f.isSynthetic()) out.add(f);
        }
        return out;
    }

    private static boolean isOption(Field f) {
        return f.isAnnotationPresent(Toggle.class) || f.isAnnotationPresent(Slider.class) || f.isAnnotationPresent(NumberField.class)
            || f.isAnnotationPresent(Text.class) || f.isAnnotationPresent(Dropdown.class) || f.isAnnotationPresent(ColorOption.class)
            || f.isAnnotationPresent(Keybinding.class) || f.isAnnotationPresent(ListOption.class) || f.isAnnotationPresent(RangeOption.class);
    }

    private static Object get(Field f, Object owner) {
        try {
            f.setAccessible(true);
            return f.get(owner);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void add(Field f, Object owner, ConfigCategory c, List<Pending> pending) {
        Object cur = get(f, owner);
        String id = f.getName();
        Option<?> o;
        if (f.isAnnotationPresent(Toggle.class)) {
            o = c.toggle(id, (Boolean) cur);
        } else if (f.isAnnotationPresent(Slider.class)) {
            Slider s = f.getAnnotation(Slider.class);
            o = numeric(c, f, cur, s.min(), s.max(), s.step(), false);
        } else if (f.isAnnotationPresent(NumberField.class)) {
            NumberField n = f.getAnnotation(NumberField.class);
            o = numeric(c, f, cur, n.min(), n.max(), n.step(), true);
        } else if (f.isAnnotationPresent(Text.class)) {
            o = c.text(id, (String) cur).meta("maxLength", f.getAnnotation(Text.class).maxLength());
        } else if (f.isAnnotationPresent(Dropdown.class)) {
            String[] choices = f.getAnnotation(Dropdown.class).value();
            o = f.getType().isEnum() ? c.enumOf(id, (Enum) cur) : c.dropdown(id, (String) cur, List.of(choices));
        } else if (f.isAnnotationPresent(ColorOption.class)) {
            o = c.color(id, (java.awt.Color) cur, f.getAnnotation(ColorOption.class).alpha());
        } else if (f.isAnnotationPresent(Keybinding.class)) {
            o = c.keybind(id, (dev.mwtty.mwui.state.Keybind) cur);
        } else if (f.isAnnotationPresent(ListOption.class)) {
            o = c.stringList(id, (List<String>) cur);
        } else {
            RangeOption r = f.getAnnotation(RangeOption.class);
            o = c.range(id, (dev.mwtty.mwui.state.Range) cur, r.min(), r.max(), r.step());
        }
        Description d = f.getAnnotation(Description.class);
        if (d != null) {
            if (!d.name().isEmpty()) o.name(d.name());
            o.description(d.value());
        }
        if (f.isAnnotationPresent(RequiresRestart.class)) o.requiresRestart(true);
        DependsOn dep = f.getAnnotation(DependsOn.class);
        if (dep != null) pending.add(new Pending(o, dep.value(), dep.is()));
        bind(o, f, owner);
    }

    private static Option<?> numeric(ConfigCategory c, Field f, Object cur, double min, double max, double step, boolean field) {
        String id = f.getName();
        Class<?> t = f.getType();
        Option<?> o;
        if (t == int.class || t == Integer.class) o = c.intSlider(id, (Integer) cur, (int) min, (int) max);
        else if (t == float.class || t == Float.class) o = c.floatSlider(id, (Float) cur, (float) min, (float) max, (float) step);
        else if (t == double.class || t == Double.class) o = c.slider(id, (Double) cur, min, max, step);
        else throw new IllegalArgumentException("Slider/NumberField needs an int, float or double field: " + f);
        if (field) o.meta("control", "number");
        if (t == int.class || t == Integer.class) o.meta("step", step);
        return o;
    }

    /** The field follows the option, starting with its (sanitised) initial value. */
    private static <T> void bind(Option<T> option, Field f, Object owner) {
        Runnable push = () -> {
            try {
                f.set(owner, option.get());
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        };
        push.run();
        option.value().onChange(v -> push.run());
    }

    @SuppressWarnings("unchecked")
    private static void link(ConfigSpec spec, Pending p) {
        Option<Object> target = spec.get(p.target());
        p.option().dependsOn(target, v -> String.valueOf(v).equals(p.is()));
    }
}
