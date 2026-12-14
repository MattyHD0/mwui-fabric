package dev.mwtty.mwui.config.annotations;

import java.lang.annotation.*;

/** java.awt.Color field shown as a colour swatch with a picker. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface ColorOption { boolean alpha() default true; }
