package dev.mwtty.mwui.test;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.mwtty.mwui.integration.ModMenuSupport;

/** Shows the MWUI-generated settings screen behind the config button of "MWUI Test" in Mod Menu. */
public class TestModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return ModMenuSupport.screenFactory(DemoSettings.spec(), DemoSettings.manager(), DemoHud.MAIN);
    }
}
