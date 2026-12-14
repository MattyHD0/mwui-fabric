package dev.mwtty.mwui.test;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.screens.Screen;

import java.util.function.Supplier;

/** /mwui opens the component gallery, /mwui theme the theme demo, /mwui config the generated settings screen. */
public class TestModClient implements ClientModInitializer {
    private static Supplier<Screen> pending;
    private static GalleryScreen gallery;
    private static int dumpCountdown;

    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            LiteralArgumentBuilder<FabricClientCommandSource> root = ClientCommands.literal("mwui")
                .executes(ctx -> open(() -> {
                    gallery = new GalleryScreen();
                    dumpCountdown = 60; // layout dump to run/mwui-layout.txt, for debugging
                    return gallery;
                }))
                .then(ClientCommands.literal("theme").executes(ctx -> open(ThemeDemoScreen::new)))
                .then(ClientCommands.literal("config").executes(ctx -> open(() ->
                    dev.mwtty.mwui.screen.ConfigScreen.of(DemoSettings.spec(), DemoSettings.manager(), null))));
            dispatcher.register(root);
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (gallery != null && --dumpCountdown == 0) {
                LayoutDump.write(gallery.getWindow(), java.nio.file.Path.of("mwui-layout.txt"));
            }
            if (pending != null) {
                Supplier<Screen> screen = pending;
                pending = null;
                mc.setScreenAndShow(screen.get());
            }
        });
    }

    /** Deferred to the next tick: the chat screen closes right after a command runs. */
    private static int open(Supplier<Screen> screen) {
        pending = screen;
        return 1;
    }
}
