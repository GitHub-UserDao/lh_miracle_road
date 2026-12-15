package dev.lhkongyu.lhmiracleroad.renderType;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.lhkongyu.lhmiracleroad.client.shaders.LHInternalShaders;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.util.Mth;
import net.minecraftforge.client.model.pipeline.VertexConsumerWrapper;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL30C;

import java.util.function.Consumer;

final class PowderRimRenderer {
    private static final BufferBuilder MASK_VERTICES = new BufferBuilder(4096);
    private static final BufferBuilder SCREEN_VERTICES = new BufferBuilder(256);
    private static final int[] VIEWPORT = new int[4];
    private static final int[] SAVED_TEXTURES = new int[4];
    private static final float[] CLEAR_COLOR = {0, 0, 0, 0};
    private static final float[] CLEAR_DEPTH = {1};
    private static TextureTarget mask;
    private static TextureTarget distance;
    private static boolean drawing;
    private static int maskX, maskY, maskWidth, maskHeight;

    static void resetOutlineMask() {
        maskWidth = maskHeight = 0;
    }

    static boolean hasOutlineMask() {
        return maskWidth > 0;
    }

    static void setupOutlineMask(ShaderInstance shader) {
        shader.safeGetUniform("OutlineCrop").set(maskX, maskY, maskWidth, maskHeight);
        if (maskWidth > 0) RenderSystem.setShaderTexture(4, mask.getColorTextureId());
    }

    private PowderRimRenderer() {
    }

    static boolean isReady() {
        return LHInternalShaders.getPowderMask() != null && LHInternalShaders.getPowderDistance() != null
                && LHInternalShaders.getPowderRim() != null;
    }

    static boolean render(MultiBufferSource buffers, boolean trident, int argb, boolean powder, Consumer<VertexConsumer> emitModel) {
        return render(buffers, trident ? ItemOutlineRenderType.TRIDENT_POWDER_MASK : ItemOutlineRenderType.POWDER_MASK,
                argb, powder, DeferredItemOutlines.drawing(), emitModel);
    }

    static boolean render(MultiBufferSource buffers, RenderType maskLayer, int argb, boolean powder,
                          boolean afterBase, Consumer<VertexConsumer> emitModel) {
        if (drawing || !isReady() || !(buffers instanceof MultiBufferSource.BufferSource source)) return false;
        drawing = true;
        try {
            // Finish the shared item batch before switching framebuffer. Fixed world buffers stay queued.
            source.endLastBatch();
            GL11C.glGetIntegerv(GL11C.GL_VIEWPORT, VIEWPORT);
            if (VIEWPORT[2] <= 0 || VIEWPORT[3] <= 0) return true;

            var projection = new Matrix4f(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix());
            var vertices = new MaskVertices(MASK_VERTICES, projection);
            MASK_VERTICES.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
            emitModel.accept(vertices);
            if (vertices.invalidProjection) return false;
            if (!vertices.hasBounds) return true;

            float span = Math.max(vertices.maxX - vertices.minX, vertices.maxY - vertices.minY);
            float reach = Mth.clamp(span * 0.1435F, 5.25F, 29.75F);
            int search = Mth.ceil(reach) + 1;
            int pad = search + 2;
            int left = Math.max(VIEWPORT[0], Mth.floor(vertices.minX) - pad);
            int bottom = Math.max(VIEWPORT[1], Mth.floor(vertices.minY) - pad);
            int right = Math.min(VIEWPORT[0] + VIEWPORT[2], Mth.ceil(vertices.maxX) + pad);
            int top = Math.min(VIEWPORT[1] + VIEWPORT[3], Mth.ceil(vertices.maxY) + pad);
            if (left >= right || bottom >= top) return true;

            drawPasses(maskLayer, argb, left, bottom, right - left, top - bottom, search, reach, powder, afterBase);
            return true;
        } finally {
            if (MASK_VERTICES.building()) {
                var unused = MASK_VERTICES.endOrDiscardIfEmpty();
                if (unused != null) unused.release();
            }
            drawing = false;
        }
    }

    private static void drawPasses(RenderType maskLayer, int argb, int x, int y, int width, int height,
                                   int searchRadius, float reach, boolean powder, boolean afterBase) {
        int drawFramebuffer = GL11C.glGetInteger(GL30C.GL_DRAW_FRAMEBUFFER_BINDING);
        int readFramebuffer = GL11C.glGetInteger(GL30C.GL_READ_FRAMEBUFFER_BINDING);
        boolean scissor = GL11C.glIsEnabled(GL11C.GL_SCISSOR_TEST);
        for (int i = 0; i < SAVED_TEXTURES.length; i++) SAVED_TEXTURES[i] = RenderSystem.getShaderTexture(i);

        try {
            if (scissor) GL11C.glDisable(GL11C.GL_SCISSOR_TEST);
            ensureTargets(width, height);
            mask.bindWrite(false);
            RenderSystem.viewport(VIEWPORT[0] - x, VIEWPORT[1] - y, VIEWPORT[2], VIEWPORT[3]);
            RenderSystem.colorMask(true, true, true, true);
            RenderSystem.depthMask(true);
            GL30C.glClearBufferfv(GL11C.GL_COLOR, 0, CLEAR_COLOR);
            GL30C.glClearBufferfv(GL11C.GL_DEPTH, 0, CLEAR_DEPTH);

            // After the base pass the item itself is already in scene depth. Comparing it to
            // its reprojected faces would punch holes in the mask. The final rim is depth tested.
            var scene = Minecraft.getInstance().getMainRenderTarget();
            boolean useSceneDepth = !afterBase
                    && drawFramebuffer == scene.frameBufferId && scene.getDepthTextureId() > 0
                    && x >= 0 && y >= 0 && x + width <= scene.width && y + height <= scene.height;
            RenderSystem.setShaderTexture(1, useSceneDepth ? scene.getDepthTextureId() : 0);
            var maskShader = LHInternalShaders.getPowderMask();
            maskShader.safeGetUniform("UseSceneDepth").set(useSceneDepth ? 1 : 0);
            maskShader.safeGetUniform("DepthSlopeLimit").set(DeferredItemOutlines.slopeLimit());
            maskShader.safeGetUniform("Crop").set(x, y, width, height);
            maskLayer.end(MASK_VERTICES, RenderSystem.getVertexSorting());

            // After compositing, the base item cannot cover the overlapping part of the eight
            // shifted copies. Reuse its exact silhouette to keep the surface clear of those copies.
            if (afterBase) {
                maskX = x;
                maskY = y;
                maskWidth = width;
                maskHeight = height;
            }
            RenderSystem.setShaderTexture(0, mask.getColorTextureId());
            if (powder) {
                distance.bindWrite(false);
                RenderSystem.viewport(0, 0, width, height);
                var distanceShader = LHInternalShaders.getPowderDistance();
                distanceShader.safeGetUniform("RegionSize").set(width, height);
                distanceShader.safeGetUniform("SearchRadius").set(searchRadius);
                drawQuad(ItemOutlineRenderType.POWDER_DISTANCE, -1, -1, 1, 1);
            }

            restoreFramebuffer(drawFramebuffer, readFramebuffer);
            if (scissor) GL11C.glEnable(GL11C.GL_SCISSOR_TEST);
            RenderSystem.setShaderTexture(1, distance.getColorTextureId());
            RenderSystem.setShaderTexture(2, mask.getDepthTextureId());
            if (powder) RenderSystem.setShaderTexture(3, ItemOutlineRenderType.powderStrokeTexture());
            var rimShader = LHInternalShaders.getPowderRim();
            rimShader.safeGetUniform("Crop").set(x, y, width, height);
            rimShader.safeGetUniform("SearchRadius").set(powder ? searchRadius : 0);
            rimShader.safeGetUniform("SurfaceTint").set(afterBase
                    ? ItemOutlineRenderType.tintStrength() : 0.0F);
            rimShader.safeGetUniform("Reach").set(reach);
            rimShader.safeGetUniform("Tint").set((argb >> 16 & 255) / 255.0F, (argb >> 8 & 255) / 255.0F,
                    (argb & 255) / 255.0F, (argb >>> 24) / 255.0F);
            drawQuad(ItemOutlineRenderType.POWDER_RIM,
                    ndc(x - VIEWPORT[0], VIEWPORT[2]), ndc(y - VIEWPORT[1], VIEWPORT[3]),
                    ndc(x + width - VIEWPORT[0], VIEWPORT[2]), ndc(y + height - VIEWPORT[1], VIEWPORT[3]));
        } finally {
            restoreFramebuffer(drawFramebuffer, readFramebuffer);
            if (scissor) GL11C.glEnable(GL11C.GL_SCISSOR_TEST);
            for (int i = 0; i < SAVED_TEXTURES.length; i++) RenderSystem.setShaderTexture(i, SAVED_TEXTURES[i]);
        }
    }

    private static void ensureTargets(int width, int height) {
        if (mask != null && distance != null && width <= mask.width && height <= mask.height) return;
        int capacityWidth = Math.max((width + 31) / 32 * 32, mask == null ? 0 : mask.width);
        int capacityHeight = Math.max((height + 31) / 32 * 32, mask == null ? 0 : mask.height);
        mask = sizeTarget(mask, capacityWidth, capacityHeight, true);
        distance = sizeTarget(distance, capacityWidth, capacityHeight, false);
    }

    private static TextureTarget sizeTarget(TextureTarget target, int width, int height, boolean useDepth) {
        if (target == null) return new TextureTarget(width, height, useDepth, Minecraft.ON_OSX);
        target.resize(width, height, Minecraft.ON_OSX);
        return target;
    }

    private static void restoreFramebuffer(int drawFramebuffer, int readFramebuffer) {
        GlStateManager._glBindFramebuffer(GL30C.GL_DRAW_FRAMEBUFFER, drawFramebuffer);
        GlStateManager._glBindFramebuffer(GL30C.GL_READ_FRAMEBUFFER, readFramebuffer);
        RenderSystem.viewport(VIEWPORT[0], VIEWPORT[1], VIEWPORT[2], VIEWPORT[3]);
    }

    private static float ndc(int pixel, int size) {
        return 2.0F * pixel / size - 1.0F;
    }

    private static void drawQuad(RenderType type, float left, float bottom, float right, float top) {
        SCREEN_VERTICES.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        SCREEN_VERTICES.vertex(left, bottom, 0).endVertex();
        SCREEN_VERTICES.vertex(right, bottom, 0).endVertex();
        SCREEN_VERTICES.vertex(right, top, 0).endVertex();
        SCREEN_VERTICES.vertex(left, top, 0).endVertex();
        type.end(SCREEN_VERTICES, RenderSystem.getVertexSorting());
    }

    private static final class MaskVertices extends VertexConsumerWrapper {
        private final Matrix4f projection;
        private final Vector3f position = new Vector3f();
        private final Vector4f clip = new Vector4f();
        private final Vector4f first = new Vector4f();
        private final Vector4f previous = new Vector4f();
        private final Vector4f intersection = new Vector4f();
        private float minX = Float.POSITIVE_INFINITY;
        private float minY = Float.POSITIVE_INFINITY;
        private float maxX = Float.NEGATIVE_INFINITY;
        private float maxY = Float.NEGATIVE_INFINITY;
        private boolean hasBounds;
        private boolean invalidProjection;
        private int corner;

        private MaskVertices(VertexConsumer buffer, Matrix4f projection) {
            super(buffer);
            this.projection = projection;
        }

        @Override
        public void vertex(float x, float y, float z, float red, float green, float blue, float alpha,
                           float u, float v, int overlay, int light, float normalX, float normalY, float normalZ) {
            put(x, y, z, u, v);
        }

        @Override
        public void putBulkData(PoseStack.Pose pose, BakedQuad quad, float red, float green, float blue,
                                float alpha, int light, int overlay, boolean readExistingColor) {
            int[] data = quad.getVertices();
            int stride = data.length / 4;
            if (data.length % 4 != 0 || stride < 6) return;
            for (int i = 0; i < data.length; i += stride) {
                pose.pose().transformPosition(Float.intBitsToFloat(data[i]), Float.intBitsToFloat(data[i + 1]),
                        Float.intBitsToFloat(data[i + 2]), position);
                put(position.x, position.y, position.z, Float.intBitsToFloat(data[i + 4]), Float.intBitsToFloat(data[i + 5]));
            }
        }

        private void put(float x, float y, float z, float u, float v) {
            parent.vertex(x, y, z).uv(u, v).endVertex();
            projection.transform(clip.set(x, y, z, 1.0F));
            if (!clip.isFinite()) {
                invalidProjection = true;
                return;
            }
            if (clip.z >= -clip.w) include(clip);
            if (corner == 0) first.set(clip);
            else includeNearIntersection(previous, clip);
            // The quad is uploaded as triangles, with 0–2 as the shared edge.
            if (corner >= 2) includeNearIntersection(first, clip);
            previous.set(clip);
            corner = (corner + 1) & 3;
        }

        private void includeNearIntersection(Vector4f a, Vector4f b) {
            float start = a.z + a.w;
            float end = b.z + b.w;
            if ((start >= 0.0F) == (end >= 0.0F)) return;
            include(a.lerp(b, start / (start - end), intersection));
        }

        private void include(Vector4f point) {
            if (point.w <= 1.0E-6F) {
                invalidProjection = true;
                return;
            }
            float screenX = VIEWPORT[0] + (point.x / point.w + 1.0F) * 0.5F * VIEWPORT[2];
            float screenY = VIEWPORT[1] + (point.y / point.w + 1.0F) * 0.5F * VIEWPORT[3];
            minX = Math.min(minX, screenX);
            minY = Math.min(minY, screenY);
            maxX = Math.max(maxX, screenX);
            maxY = Math.max(maxY, screenY);
            hasBounds = true;
        }
    }
}
