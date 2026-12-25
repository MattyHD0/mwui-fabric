package dev.mwtty.mwui.test.mixin;

import dev.mwtty.mwui.test.LiveTests;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** During an in-game test the real mouse does nothing, and the game does not capture it. */
@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
    @Inject(method = {"onButton", "onScroll", "onMove", "onDrop"}, at = @At("HEAD"), cancellable = true)
    private void mwui$ignoreRealMouse(CallbackInfo ci) {
        if (LiveTests.blocksInput()) ci.cancel();
    }

    @Inject(method = {"grabMouse", "releaseMouse"}, at = @At("HEAD"), cancellable = true)
    private void mwui$leaveCursorAlone(CallbackInfo ci) {
        if (LiveTests.RUNNING) ci.cancel();
    }

    /** Only in 26.3. */
    @Inject(method = "resyncMousePosition", at = @At("HEAD"), cancellable = true, require = 0)
    private void mwui$keepTestPosition(CallbackInfo ci) {
        if (LiveTests.RUNNING) ci.cancel();
    }
}
