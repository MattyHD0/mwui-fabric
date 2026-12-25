package dev.mwtty.mwui.hud;

import gg.essential.elementa.renderer.ElementaRenderState;
import gg.essential.elementa.renderer.ElementaRenderer;
import gg.essential.universal.UGraphics;
import gg.essential.universal.render.UGpuDevice;
import gg.essential.universal.render.UGpuFormat;
import gg.essential.universal.render.UGpuTexture;
import gg.essential.universal.render.UGpuTextureView;
import gg.essential.universal.utils.DrawUGpuTextureKt;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Renders one overlay to a texture and puts it on the HUD, the same way Elementa draws its screens. */
final class HudRenderer {
    private ElementaRenderer renderer;
    private UGpuTextureView view;
    private int width, height;

    void draw(GuiGraphicsExtractor graphics, ElementaRenderState state) {
        if (state.getBoundsX2() <= state.getBoundsX1() || state.getBoundsY2() <= state.getBoundsY1()) return;
        int w = Math.max(1, state.getScreenWidth()), h = Math.max(1, state.getScreenHeight());
        if (renderer == null) renderer = new ElementaRenderer();
        if (view == null || w != width || h != height) resize(w, h);
        renderer.renderToTexture(view, 0, 0, 0, 0, w, h, state);
        DrawUGpuTextureKt.drawTexture(graphics, view);
    }

    private void resize(int w, int h) {
        if (view != null) {
            UGpuTexture old = view.getTexture();
            try {
                view.close();
                old.close();
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        }
        UGpuDevice device = UGraphics.getDevice();
        UGpuTexture texture = device.createTexture(null,
            UGpuTexture.Usage.Companion.getTEXTURE_BINDING().plus(UGpuTexture.Usage.Companion.getRENDER_ATTACHMENT()),
            UGpuFormat.Companion.getDEFAULT_RGBA(), w, h, 1);
        view = device.createTextureView(texture, 0, 1);
        width = w;
        height = h;
    }
}
