package dev.mwui.test;

import dev.mwui.config.ConfigManager;
import dev.mwui.config.ConfigScanner;
import dev.mwui.config.ConfigSpec;

/** The testmod's own settings: loaded once, saved to config/mwui-test.json whenever a value changes. */
public final class DemoSettings {
    private static ConfigSpec spec;
    private static ConfigManager manager;
    private static GalleryScreen.DemoConfig values;

    private DemoSettings() {}

    private static synchronized void init() {
        if (spec != null) return;
        values = new GalleryScreen.DemoConfig();
        spec = ConfigScanner.of("mwui-test", values);
        // fixed example of the other config features: descriptions, restart badge, hiding when disabled
        spec.<Boolean>get("fancy").description("Only available while Enabled is on").hideWhenDisabled(true);
        spec.<Boolean>get("enabled").description("Master switch for the demo");
        spec.<Integer>get("volume").description("Loudness from 0 to 100").requiresRestart(true);
        spec.<String>get("nickname").description("Try clearing it or typing a space").validator(v ->
            v.isBlank() ? "Nickname cannot be empty" : v.contains(" ") ? "Nickname cannot contain spaces" : null);
        manager = ConfigManager.forMod(spec);
        manager.load();
        manager.enableAutoSave(500);
    }

    public static ConfigSpec spec() { init(); return spec; }

    public static ConfigManager manager() { init(); return manager; }
}
