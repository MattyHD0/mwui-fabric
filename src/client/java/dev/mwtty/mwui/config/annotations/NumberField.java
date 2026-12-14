package dev.mwtty.mwui.config.annotations;

import java.lang.annotation.*;

/** int, float or double field shown as a number input. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface NumberField {
    double min();
    double max();
    double step() default 1;
}
