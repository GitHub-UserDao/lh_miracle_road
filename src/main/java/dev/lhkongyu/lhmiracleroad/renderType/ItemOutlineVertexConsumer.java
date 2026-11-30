package dev.lhkongyu.lhmiracleroad.renderType;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.util.Mth;
import net.minecraftforge.client.model.pipeline.VertexConsumerWrapper;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class ItemOutlineVertexConsumer extends VertexConsumerWrapper {
    private final int red;
    private final int green;
    private final int blue;
    private final int alpha;
    private final Matrix4f viewToModel;
    private final Vector3f modelPosition;
    private final float offsetX;
    private final float offsetY;

    public ItemOutlineVertexConsumer(VertexConsumer delegate, int argb) {
        this(delegate, argb, null, 0.0F, 0.0F);
    }

    public static ItemOutlineVertexConsumer forModel(VertexConsumer delegate, int argb,
                                                     Matrix4f viewToModel, float offsetX, float offsetY) {
        return new ItemOutlineVertexConsumer(delegate, argb, viewToModel, offsetX, offsetY);
    }

    private ItemOutlineVertexConsumer(VertexConsumer delegate, int argb,
                                      Matrix4f viewToModel, float offsetX, float offsetY) {
        super(delegate);
        this.alpha = argb >>> 24 & 255;
        this.red = argb >>> 16 & 255;
        this.green = argb >>> 8 & 255;
        this.blue = argb & 255;
        this.viewToModel = viewToModel;
        this.modelPosition = viewToModel == null ? null : new Vector3f();
        this.offsetX = offsetX;
        this.offsetY = offsetY;
    }

    @Override
    public void vertex(float x, float y, float z, float red, float green, float blue, float alpha,
                       float u, float v, int overlay, int light, float normalX, float normalY, float normalZ) {
        if (viewToModel == null) {
            parent.vertex(x, y, z, red, green, blue, alpha, u, v, overlay, light, normalX, normalY, normalZ);
            return;
        }
        // ModelPart supplies transformed vertices, unlike a baked item quad.
        viewToModel.transformPosition(x, y, z, modelPosition);
        parent.vertex(x + offsetX, y + offsetY, z)
                .color(this.red, this.green, this.blue, this.alpha)
                .uv(u, v)
                .overlayCoords(pack(modelPosition.x + modelPosition.z * 0.17F),
                        pack(modelPosition.y + modelPosition.z * 0.10F))
                .uv2(light).normal(normalX, normalY, normalZ).endVertex();
    }

    @Override
    public void putBulkData(PoseStack.Pose pose, BakedQuad quad, float red, float green, float blue,
                            float alpha, int light, int overlay, boolean readExistingColor) {
        int[] data = quad.getVertices();
        int stride = data.length / 4;
        if (data.length % 4 != 0 || stride < 6) return;

        // Use the unused overlay UV slot so the highlight stays attached to the item through rotations.
        for (int i = 0; i < data.length; i += stride) {
            float x = Float.intBitsToFloat(data[i]);
            float y = Float.intBitsToFloat(data[i + 1]);
            float z = Float.intBitsToFloat(data[i + 2]);
            parent.vertex(pose.pose(), x, y, z)
                    .color(this.red, this.green, this.blue, this.alpha)
                    .uv(Float.intBitsToFloat(data[i + 4]), Float.intBitsToFloat(data[i + 5]))
                    .overlayCoords(pack(x + z * 0.17F), pack(y + z * 0.10F))
                    .uv2(light)
                    .normal(0.0F, 0.0F, 1.0F)
                    .endVertex();
        }
    }

    private static int pack(float value) {
        return Math.round(Mth.clamp(value, -7.5F, 7.5F) * 4096.0F);
    }
}
