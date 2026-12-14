package dev.mwtty.mwui.config.annotations;

import java.lang.annotation.*;

/** boolean field shown as a switch. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface Toggle {}
