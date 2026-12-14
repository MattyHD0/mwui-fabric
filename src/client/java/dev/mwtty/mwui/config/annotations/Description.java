package dev.mwtty.mwui.config.annotations;

import java.lang.annotation.*;

/** Display text for an option: {@code name} (defaults to the humanised field name) and a longer {@code value}. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface Description {
    String value() default "";
    String name() default "";
}
