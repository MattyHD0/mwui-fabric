package dev.mwtty.mwui.config.annotations;

import java.lang.annotation.*;

/** On a field whose type holds options (or on that type itself): its fields form a category with this name. */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.TYPE})
public @interface Category { String value(); }
