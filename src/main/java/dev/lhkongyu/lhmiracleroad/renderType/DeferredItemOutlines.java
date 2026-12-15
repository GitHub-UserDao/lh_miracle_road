package dev.lhkongyu.lhmiracleroad.renderType;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.lhkongyu.lhmiracleroad.LHMiracleRoad;
import dev.lhkongyu.lhmiracleroad.client.shaders.OutlineShaderPack;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/** Reuse the normal outline shaders once Iris has finished compositing the world. */
@Mod.EventBusSubscriber(modid = LHMiracleRoad.MODID, value = Dist.CLIENT)
public final class DeferredItemOutlines {
    private record Draw(PoseStack pose, Matrix4f projection, Matrix4f modelView, float slopeLimit,
                        BiConsumer<PoseStack, MultiBufferSource> render) {}

    private static final List<Draw> QUEUE = new ArrayList<>();
    private static MultiBufferSource.BufferSource buffers;
    private static boolean inLevel;
    private static boolean drawing;
    private static float slopeLimit;

    private DeferredItemOutlines() {}

    public static void beginLevel() {
        QUEUE.clear();
        PowderRimRenderer.resetOutlineMask();
        inLevel = OutlineShaderPack.available();
    }

    public static void endLevel() {
        inLevel = false;
        // A custom hand renderer may have replaced the vanilla lightmap call.
        flush();
    }

    // Oculus can keep batching entities even when a pack is switched off. Never rely on
    // that batch drawing our eight offset copies before the opaque model.
    public static boolean shouldDefer(OutlineShaderPack pack, boolean gui) {
        return !gui && inLevel && !drawing && pack != OutlineShaderPack.SHADOW;
    }

    static float slopeLimit() {
        return slopeLimit;
    }

    public static boolean drawing() {
        return drawing;
    }

    public static void enqueue(PoseStack pose, boolean firstPerson, OutlineShaderPack pack,
                               BiConsumer<PoseStack, MultiBufferSource> render) {
        var snapshot = new PoseStack();
        snapshot.last().pose().set(pose.last().pose());
        snapshot.last().normal().set(pose.last().normal());
        var projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        boolean shaders = pack == OutlineShaderPack.WORLD;
        if (shaders && firstPerson) projection.translateLocal(0.0F, 0.0F, -0.0004F);
        // Iris compresses hand depth. Keep the world tolerance small to preserve occlusion.
        float limit = shaders ? (firstPerson ? 0.0015F : 0.00006F) : 0.0F;
        QUEUE.add(new Draw(snapshot, projection, new Matrix4f(RenderSystem.getModelViewMatrix()), limit, render));
    }

    @SubscribeEvent
    public static void afterLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) flush();
    }

    public static void flush() {
        if (QUEUE.isEmpty() || drawing) return;
        if (buffers == null) buffers = MultiBufferSource.immediate(new BufferBuilder(16384));
        var projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        var sorting = RenderSystem.getVertexSorting();
        var view = RenderSystem.getModelViewStack();
        var shader = RenderSystem.getShader();
        int texture = RenderSystem.getShaderTexture(0);
        int maskTexture = RenderSystem.getShaderTexture(4);
        drawing = true;
        view.pushPose();
        try {
            for (Draw draw : QUEUE) {
                PowderRimRenderer.resetOutlineMask();
                slopeLimit = draw.slopeLimit;
                RenderSystem.setProjectionMatrix(draw.projection, sorting);
                view.last().pose().set(draw.modelView);
                RenderSystem.applyModelViewMatrix();
                draw.render.accept(draw.pose, buffers);
                buffers.endBatch();
            }
        } finally {
            drawing = false;
            slopeLimit = 0.0F;
            PowderRimRenderer.resetOutlineMask();
            QUEUE.clear();
            view.popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(projection, sorting);
            RenderSystem.setShaderTexture(0, texture);
            RenderSystem.setShaderTexture(4, maskTexture);
            RenderSystem.setShader(() -> shader);
        }
    }
}
