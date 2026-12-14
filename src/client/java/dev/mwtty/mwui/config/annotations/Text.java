package dev.mwtty.mwui.config.annotations;

import java.lang.annotation.*;

/** String field shown as a text input. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface Text { int maxLength() default -1; }
