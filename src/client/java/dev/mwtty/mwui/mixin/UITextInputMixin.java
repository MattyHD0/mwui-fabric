package dev.mwtty.mwui.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.components.input.UITextInput;
import gg.essential.elementa.font.FontProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Elementa's text inputs draw with the font of the component but measure with the one of Minecraft, which puts the cursor
 * and the selection in the wrong place with any other font. In the calls below, bit 2 of the mask means "default font".
 */
@Mixin(value = UITextInput.class, remap = false)
abstract class UITextInputMixin {
    @WrapOperation(method = {"scrollIntoView", "recalculateDimensions", "extractComponent"}, at = @At(value = "INVOKE",
        target = "Lgg/essential/elementa/dsl/UtilitiesKt;width$default(Ljava/lang/String;FLgg/essential/elementa/font/FontProvider;ILjava/lang/Object;)F"))
    private float mwui$ownFont(String text, float scale, FontProvider font, int mask, Object marker, Operation<Float> width) {
        return width.call(text, scale, ((UIComponent) (Object) this).getFontProvider(), mask & ~2, marker);
    }
}
