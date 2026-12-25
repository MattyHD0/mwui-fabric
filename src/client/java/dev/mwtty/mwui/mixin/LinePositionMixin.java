package dev.mwtty.mwui.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import gg.essential.elementa.components.input.AbstractTextInput;
import gg.essential.elementa.font.FontProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;

/** See {@link UITextInputMixin}. */
@Mixin(targets = "gg.essential.elementa.components.input.AbstractTextInput$LinePosition", remap = false)
abstract class LinePositionMixin {
    @Shadow @Final AbstractTextInput this$0;

    /** Where the cursor goes. */
    @WrapOperation(method = "*", at = @At(value = "INVOKE",
        target = "Lgg/essential/elementa/dsl/UtilitiesKt;width$default(Ljava/lang/String;FLgg/essential/elementa/font/FontProvider;ILjava/lang/Object;)F"))
    private float mwui$ownFont(String text, float scale, FontProvider font, int mask, Object marker, Operation<Float> width) {
        return width.call(text, scale, this$0.getFontProvider(), mask & ~2, marker);
    }
}
