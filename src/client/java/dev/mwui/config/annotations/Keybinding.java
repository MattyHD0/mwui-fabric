package dev.mwui.config.annotations;

import java.lang.annotation.*;

/** dev.mwui.state.Keybind field shown as a key capture box. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface Keybinding {}
