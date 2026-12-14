package dev.mwtty.mwui.config.annotations;

import java.lang.annotation.*;

/** enum field, or String field restricted to {@link #value()}, shown as a dropdown. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface Dropdown { String[] value() default {}; }
