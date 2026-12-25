package dev.mwtty.mwui.test.mixin;

import dev.mwtty.mwui.test.LiveTests;
import net.minecraft.client.KeyboardHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** During an in-game test the real keyboard does nothing. */
@Mixin(KeyboardHandler.class)
abstract class KeyboardHandlerMixin {
    @Inject(method = {"keyPress", "charTyped"}, at = @At("HEAD"), cancellable = true)
    private void mwui$ignoreRealKeys(CallbackInfo ci) {
        if (LiveTests.blocksInput()) ci.cancel();
    }

    /** The first two are 26.3, the last one 26.2. */
    @Inject(method = {"textInput", "textEditing", "preeditCallback"}, at = @At("HEAD"), cancellable = true, require = 0)
    private void mwui$ignoreRealText(CallbackInfo ci) {
        if (LiveTests.blocksInput()) ci.cancel();
    }
}
