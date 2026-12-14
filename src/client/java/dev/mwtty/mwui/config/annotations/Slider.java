package dev.mwtty.mwui.config.annotations;

import java.lang.annotation.*;

/** int, float or double field shown as a slider. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface Slider {
    double min();
    double max();
    double step() default 1;
}
