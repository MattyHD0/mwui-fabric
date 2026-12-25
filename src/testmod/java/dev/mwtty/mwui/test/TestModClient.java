package dev.mwtty.mwui.test;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.screens.Screen;

import java.util.Locale;
import java.util.function.Supplier;

/** /mwui opens the component gallery, /mwui hud shows or hides the demo overlays (/mwui hud edit moves them), /mwui theme the theme demo, /mwui config the generated settings screen, /mwui stress the list benchmarks. */
public class TestModClient implements ClientModInitializer {
    private static Supplier<Screen> pending;
    private static GalleryScreen gallery;
    private static int dumpCountdown;

    @Override
    public void onInitializeClient() {
        DemoHud.init();
        if (Showcase.RUNNING) ShowcaseHud.init();
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            LiteralArgumentBuilder<FabricClientCommandSource> root = ClientCommands.literal("mwui")
                .executes(ctx -> open(() -> {
                    gallery = new GalleryScreen();
                    dumpCountdown = 60; // layout dump to run/mwui-layout.txt, for debugging
                    return gallery;
                }))
                .then(ClientCommands.literal("theme").executes(ctx -> open(ThemeDemoScreen::new)))
                .then(ClientCommands.literal("config").executes(ctx -> open(() ->
                    dev.mwtty.mwui.screen.ConfigScreen.of(DemoSettings.spec(), DemoSettings.manager(), null).hud(DemoHud.MAIN))))
                .then(ClientCommands.literal("hud")
                    .executes(ctx -> {
                        boolean on = !DemoHud.MAIN.isEnabled();
                        DemoHud.MAIN.setEnabled(on);
                        DemoHud.OTHER.setEnabled(on);
                        return 1;
                    })
                    .then(ClientCommands.literal("edit").executes(ctx -> { DemoHud.MAIN.openEditor(); return 1; })))
                .then(stress());
            dispatcher.register(root);
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            StressBench.tick(mc);
            OverlayTest.tick(mc);
            HudTest.tick(mc);
            Showcase.tick(mc);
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

    /** /mwui stress all, or /mwui stress <component> [items] (2500 by default). */
    private static LiteralArgumentBuilder<FabricClientCommandSource> stress() {
        LiteralArgumentBuilder<FabricClientCommandSource> stress = ClientCommands.literal("stress")
            .then(ClientCommands.literal("all").executes(ctx -> { StressBench.start(); return 1; }));
        for (StressScreen.Kind kind : StressScreen.Kind.values()) {
            stress.then(ClientCommands.literal(kind.name().toLowerCase(Locale.ROOT))
                .executes(ctx -> open(() -> new StressScreen(kind, 2500)))
                .then(ClientCommands.argument("items", IntegerArgumentType.integer(4, 20000)).executes(ctx -> {
                    int items = IntegerArgumentType.getInteger(ctx, "items");
                    return open(() -> new StressScreen(kind, items));
                })));
        }
        return stress;
    }

    /** Deferred to the next tick: the chat screen closes right after a command runs. */
    private static int open(Supplier<Screen> screen) {
        pending = screen;
        return 1;
    }
}
