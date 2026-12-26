package dev.mwtty.mwui.config;

/** One item of a {@link ConfigCategory}: an option, or a section with several. */
public sealed interface ConfigEntry permits Option, ConfigSection {
    String id();

    String name();

    String description();
}
