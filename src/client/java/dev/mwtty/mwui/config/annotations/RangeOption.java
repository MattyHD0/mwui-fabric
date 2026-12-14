package dev.mwtty.mwui.config.annotations;

import java.lang.annotation.*;

/** dev.mwtty.mwui.state.Range field shown as a two-thumb slider. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface RangeOption {
    double min();
    double max();
    double step() default 1;
}
