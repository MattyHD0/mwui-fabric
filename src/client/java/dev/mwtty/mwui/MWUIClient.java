package dev.mwtty.mwui;

import dev.mwtty.mwui.component.hud.ItemPicture;
import dev.mwtty.mwui.core.Deferred;
import dev.mwtty.mwui.core.OffscreenScreens;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;

public class MWUIClient implements ClientModInitializer {
    public static final String MOD_ID = "mwui";

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> Deferred.drain());
        ClientTickEvents.END_CLIENT_TICK.register(mc -> OffscreenScreens.release());
        PictureInPictureRendererRegistry.register(context -> new ItemPicture.Renderer());
    }
}
