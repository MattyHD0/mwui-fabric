package dev.mwtty.mwui.hud;

import gg.essential.elementa.ElementaVersion;
import gg.essential.elementa.renderer.ElementaExtractor;
import gg.essential.elementa.renderer.PostProcessingRenderer;
import gg.essential.elementa.renderer.SpecialRenderer;
import gg.essential.universal.render.UGpuSampler;
import gg.essential.universal.render.UGpuTextureView;
import gg.essential.universal.render.URenderPipeline;
import gg.essential.universal.vertex.UVertexConsumer;
import kotlin.Pair;
import kotlin.Unit;
import kotlin.jvm.functions.Function3;

import java.awt.Color;
import java.util.List;

/**
 * Lets several windows draw into one frame, each at its own scale. Components turn GUI units into pixels themselves
 * with {@link #getGuiScale()}, so changing it resizes them without any blur.
 */
record ScaledExtractor(ElementaExtractor target, float baseScale, float scale) implements ElementaExtractor {
    @Override public float getGuiScale() { return baseScale * scale; }

    @Override public ElementaVersion getVersion() { return target.getVersion(); }

    // Elementa's ScissorEffect, the only one that clips, uses the scale of the game instead of getGuiScale()
    @Override public void pushScissor(int a, int b, int c, int d) { target.pushScissor(px(a), px(b), px(c), px(d)); }

    @Override public void pushScissorRaw(int a, int b, int c, int d) { target.pushScissorRaw(px(a), px(b), px(c), px(d)); }

    private int px(int v) { return Math.round(v * scale); }

    @Override public void popScissor() { target.popScissor(); }

    @Override public boolean isVisible(int l, int t, int r, int b) { return target.isVisible(l, t, r, b); }

    @Override public void fill(int l, int t, int r, int b, Color color) { target.fill(l, t, r, b, color); }

    @Override
    public void blit(int l, int t, int r, int b, float u0, float v0, float u1, float v1, UGpuTextureView texture,
                     UGpuSampler sampler, boolean blend, boolean premultiplied, Color color) {
        target.blit(l, t, r, b, u0, v0, u1, v1, texture, sampler, blend, premultiplied, color);
    }

    @Override
    public void custom(int l, int t, int r, int b, URenderPipeline pipeline,
                       List<? extends Pair<? extends UGpuTextureView, ? extends UGpuSampler>> textures, int vertices,
                       Function3<? super UVertexConsumer, ? super Integer, ? super Integer, Unit> draw) {
        target.custom(l, t, r, b, pipeline, textures, vertices, draw);
    }

    @Override
    public <T> void special(int l, int t, int r, int b, SpecialRenderer.Factory<T> factory, T state) {
        target.special(l, t, r, b, factory, state);
    }

    @Override
    public <T> void pushPostProcessing(PostProcessingRenderer.Factory<T> factory, T state) { target.pushPostProcessing(factory, state); }

    @Override
    public void popPostProcessing(PostProcessingRenderer.Factory<?> factory) { target.popPostProcessing(factory); }
}
