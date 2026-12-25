package dev.mwtty.mwui.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import gg.essential.elementa.UIComponent;
import gg.essential.elementa.components.input.AbstractTextInput;
import gg.essential.elementa.font.FontProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/** See {@link UITextInputMixin}. */
@Mixin(value = AbstractTextInput.class, remap = false)
abstract class AbstractTextInputMixin {
    /** Where the lines of a text area wrap. */
    @WrapOperation(method = "splitTextForWrapping", at = @At(value = "INVOKE",
        target = "Lgg/essential/elementa/utils/TextKt;getStringSplitToWidth$default(Ljava/lang/String;FFZZLgg/essential/elementa/font/FontProvider;ILjava/lang/Object;)Ljava/util/List;"))
    private List<String> mwui$ownFont(String text, float maxWidth, float scale, boolean spaceAtEnd, boolean processColors,
                                      FontProvider font, int mask, Object marker, Operation<List<String>> split) {
        return split.call(text, maxWidth, scale, spaceAtEnd, processColors,
            ((UIComponent) (Object) this).getFontProvider(), mask & ~32, marker);
    }
}
