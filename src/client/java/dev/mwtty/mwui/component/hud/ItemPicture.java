package dev.mwtty.mwui.component.hud;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import org.joml.Vector2f;

/**
 * An item drawn at the size it has on the screen. The game draws every item to a texture with the size of a slot and
 * stretches it without smoothing, so the edges of large heads and blocks become big steps.
 *
 * @param side of the texture, in its pixels
 * @param slot size of the item in the texture; the rest is for models that stick out of the slot
 */
public record ItemPicture(TrackingItemStackRenderState item, int side, float slot, Matrix3x2fc pose,
                          ScreenRectangle scissorArea, ScreenRectangle bounds) implements PictureInPictureRenderState {
    /** The texture has this many pixels for each one of the screen, in both directions, to smooth the edges. */
    private static final int SAMPLES = 2;
    private static final int MAX_SIDE = 2048;

    @Override public int x0() { return 0; }
    @Override public int y0() { return 0; }
    @Override public int x1() { return side; }
    @Override public int y1() { return side; }
    @Override public float scale() { return slot; }

    /** Draws it where {@code graphics.item(stack, 0, 0)} would; false if that already gives the right size. */
    static boolean extract(GuiGraphicsExtractor graphics, ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        int guiScale = mc.getWindow().getGuiScale();
        int pixels = Math.round(16f * graphics.pose().m00() * guiScale);
        if (pixels == 16 * guiScale || pixels <= 0) return false;

        TrackingItemStackRenderState item = new TrackingItemStackRenderState();
        mc.getItemModelResolver().updateForTopItem(item, stack, ItemDisplayContext.GUI, mc.level, mc.player, 0);
        int margin = 0;
        if (item.isOversizedInGui()) {
            AABB box = item.getModelBoundingBox();
            double reach = Math.max(Math.max(-box.minX, box.maxX), Math.max(-box.minY, box.maxY));
            margin = (int) Math.ceil(Math.max(0, reach - 0.5) * pixels);
        }
        int shown = pixels + 2 * margin, side = Math.min(shown * SAMPLES, MAX_SIDE);

        // on whole pixels of the screen, so that each one gets exactly its own samples
        Vector2f at = graphics.pose().transformPosition(new Vector2f());
        Matrix3x2f pose = new Matrix3x2f()
            .translate((float) (Math.round(at.x * guiScale) - margin) / guiScale, (float) (Math.round(at.y * guiScale) - margin) / guiScale)
            .scale((float) shown / guiScale / side);
        ScreenRectangle scissor = graphics.scissorStack.peek();
        ScreenRectangle bounds = new ScreenRectangle(0, 0, side, side).transformMaxBounds(pose);
        if (scissor != null) bounds = scissor.intersection(bounds);
        graphics.guiRenderState.addPicturesInPictureState(
            new ItemPicture(item, side, (float) pixels * side / shown, pose, scissor, bounds));
        return true;
    }

    /** Keeps its texture while the item stays the same. */
    public static final class Renderer extends PictureInPictureRenderer<ItemPicture> {
        private final Captured captured = new Captured();
        private Object drawn;
        private float drawnSlot;

        @Override
        public void prepare(ItemPicture state, GuiRenderState gui, FeatureRenderDispatcher features, int guiScale) {
            super.prepare(state, gui, features, 1); // the size is in pixels already
        }

        @Override
        protected void renderToTexture(ItemPicture state, PoseStack pose, SubmitNodeCollector collector) {
            pose.scale(1f, -1f, -1f);
            Minecraft.getInstance().gameRenderer.lighting()
                .setupFor(state.item.usesBlockLight() ? Lighting.Entry.ITEMS_3D : Lighting.Entry.ITEMS_FLAT);
            state.item.submit(pose, collector, 0xF000F0, OverlayTexture.NO_OVERLAY, 0);
            drawn = state.item.getModelIdentity();
            drawnSlot = state.slot;
        }

        @Override
        protected boolean textureIsReadyToBlit(ItemPicture state) {
            return !state.item.isAnimated() && state.slot == drawnSlot && state.item.getModelIdentity().equals(drawn);
        }

        /** The same as the game, but smooth. Its texture classes are not named: their package depends on the version. */
        @Override
        protected void blitTexture(ItemPicture state, GuiRenderState gui) {
            super.blitTexture(state, captured);
            BlitRenderState blit = captured.blit;
            captured.blit = null;
            var nearest = blit.textureSetup().sampler0().getMagFilter();
            var linear = Enum.valueOf(nearest.getDeclaringClass(), "LINEAR");
            gui.addBlitToCurrentLayer(new BlitRenderState(blit.pipeline(),
                TextureSetup.singleTexture(blit.textureSetup().texure0(), RenderSystem.getSamplerCache().getClampToEdge(linear)),
                state.pose, 0, 0, state.side, state.side, 0f, 1f, 1f, 0f, -1, state.scissorArea, null));
        }

        @Override protected float getTranslateY(int height, int guiScale) { return height / 2f; }
        @Override public Class<ItemPicture> getRenderStateClass() { return ItemPicture.class; }
        @Override protected String getTextureLabel() { return "mwui_item"; }
    }

    private static final class Captured extends GuiRenderState {
        private BlitRenderState blit;

        @Override public void addBlitToCurrentLayer(BlitRenderState blit) { this.blit = blit; }
    }
}
