package dev.mwtty.mwui.integration;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import dev.mwtty.mwui.config.ConfigManager;
import dev.mwtty.mwui.config.ConfigSpec;
import dev.mwtty.mwui.hud.ModHud;
import dev.mwtty.mwui.screen.ConfigScreen;

/**
 * Mod Menu glue for mods built on MWUI. Only load this class when Mod Menu is installed (Mod Menu calls your
 * {@code ModMenuApi} entrypoint, so that is automatic):
 * <pre>{@code
 * public class MyModMenu implements ModMenuApi {
 *     public ConfigScreenFactory<?> getModConfigScreenFactory() {
 *         return ModMenuSupport.screenFactory(MyMod.SPEC, MyMod.MANAGER);
 *     }
 * }
 * }</pre>
 */
public final class ModMenuSupport {
    private ModMenuSupport() {}

    public static ConfigScreenFactory<ConfigScreen> screenFactory(ConfigSpec spec, ConfigManager manager) {
        return parent -> ConfigScreen.of(spec, manager, parent);
    }

    /** The settings screen with a button to edit the mod's HUD. */
    public static ConfigScreenFactory<ConfigScreen> screenFactory(ConfigSpec spec, ConfigManager manager, ModHud hud) {
        return parent -> ConfigScreen.of(spec, manager, parent).hud(hud);
    }
}
