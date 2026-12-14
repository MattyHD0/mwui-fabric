package dev.mwtty.mwui.config.annotations;

import java.lang.annotation.*;

/** The change only takes effect after restarting the game. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface RequiresRestart {}
