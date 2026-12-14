package dev.mwtty.mwui;

import dev.mwtty.mwui.core.Deferred;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public class MWUIClient implements ClientModInitializer {
    public static final String MOD_ID = "mwui";

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> Deferred.drain());
    }
}
