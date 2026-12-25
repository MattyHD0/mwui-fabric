package dev.mwtty.mwui.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.components.input.UIMultilineTextInput;
import gg.essential.elementa.font.FontProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/** See {@link UITextInputMixin}. */
@Mixin(value = UIMultilineTextInput.class, remap = false)
abstract class UIMultilineTextInputMixin {
    @WrapOperation(method = "extractComponent", at = @At(value = "INVOKE",
        target = "Lgg/essential/elementa/dsl/UtilitiesKt;width$default(Ljava/lang/String;FLgg/essential/elementa/font/FontProvider;ILjava/lang/Object;)F"))
    private float mwui$ownFont(String text, float scale, FontProvider font, int mask, Object marker, Operation<Float> width) {
        return width.call(text, scale, ((UIComponent) (Object) this).getFontProvider(), mask & ~2, marker);
    }

    /** The placeholder. */
    @WrapOperation(method = "extractComponent", at = @At(value = "INVOKE",
        target = "Lgg/essential/elementa/utils/TextKt;splitStringToWidthTruncated$default(Ljava/lang/String;FFIZZLgg/essential/elementa/font/FontProvider;Ljava/lang/String;ILjava/lang/Object;)Ljava/util/List;"))
    private List<String> mwui$ownFont(String text, float maxWidth, float scale, int maxLines, boolean spaceAtEnd, boolean processColors,
                                      FontProvider font, String suffix, int mask, Object marker, Operation<List<String>> split) {
        return split.call(text, maxWidth, scale, maxLines, spaceAtEnd, processColors,
            ((UIComponent) (Object) this).getFontProvider(), suffix, mask & ~64, marker);
    }
}
