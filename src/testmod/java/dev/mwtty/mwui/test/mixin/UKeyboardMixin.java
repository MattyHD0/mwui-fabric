package dev.mwtty.mwui.test.mixin;

import dev.mwtty.mwui.test.LiveTests;
import gg.essential.universal.UKeyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** During an in-game test only the keys the test holds are down (Ctrl and Shift are read from the keyboard directly). */
@Mixin(value = UKeyboard.class, remap = false)
abstract class UKeyboardMixin {
    @Inject(method = "isKeyDown", at = @At("HEAD"), cancellable = true)
    private static void mwui$testKeys(int key, CallbackInfoReturnable<Boolean> cir) {
        if (LiveTests.RUNNING) cir.setReturnValue(LiveTests.HELD.contains(key));
    }
}
