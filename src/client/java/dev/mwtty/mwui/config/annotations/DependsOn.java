package dev.mwtty.mwui.config.annotations;

import java.lang.annotation.*;

/** Enabled only while the option named {@code value} (a field name) equals {@code is} (compared as text, default "true"). */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface DependsOn {
    String value();
    String is() default "true";
}
