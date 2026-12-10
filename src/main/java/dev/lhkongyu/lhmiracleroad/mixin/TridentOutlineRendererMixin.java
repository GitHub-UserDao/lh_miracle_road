package dev.lhkongyu.lhmiracleroad.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.lhkongyu.lhmiracleroad.client.shaders.LHInternalShaders;
import dev.lhkongyu.lhmiracleroad.renderType.ItemOutlineColor;
import dev.lhkongyu.lhmiracleroad.renderType.ItemOutlineRenderType;
import dev.lhkongyu.lhmiracleroad.renderType.ItemOutlineVertexConsumer;
import dev.lhkongyu.lhmiracleroad.renderType.PowderOutline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.TridentModel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockEntityWithoutLevelRenderer.class)
public abstract class TridentOutlineRendererMixin {
    @Shadow private TridentModel tridentModel;

    // The shield requests the first foil buffer. Here the trident pose is already set,
    // but its normal vertex buffer has not yet been acquired.
    @Inject(method = "renderByItem", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/client/renderer/entity/ItemRenderer;getFoilBufferDirect(Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/renderer/RenderType;ZZ)Lcom/mojang/blaze3d/vertex/VertexConsumer;"),
            require = 0)
    private void lh_miracle_road$renderTridentOutline(ItemStack stack, ItemDisplayContext context, PoseStack poses,
                                                     MultiBufferSource buffers, int light, int overlay, CallbackInfo ci) {
        if (!stack.is(Items.TRIDENT) || LHInternalShaders.getRenderTypeItemOutline() == null) return;
        var level = Minecraft.getInstance().level;
        int[] colors = ItemOutlineColor.getColors(stack, level);
        if (!ItemOutlineColor.hasOutline(colors)) return;

        Matrix4f modelToView = poses.last().pose();
        if (Math.abs(modelToView.determinant3x3()) < 1.0E-8F) return;
        Matrix4f viewToModel = new Matrix4f(modelToView).invert();
        if (PowderOutline.isActive(stack, level)) {
            PowderOutline.render(modelToView, buffers, true,
                    colors[0], vertices -> tridentModel.renderToBuffer(poses, vertices, LightTexture.FULL_BRIGHT,
                            overlay, 1, 1, 1, 1));
        }
        lh_miracle_road$renderGemOutline(poses, buffers, overlay, colors, viewToModel);
        var tint = ItemOutlineVertexConsumer.forModel(buffers.getBuffer(ItemOutlineRenderType.getTridentTint()),
                colors[0], viewToModel, 0.0F, 0.0F);
        tridentModel.renderToBuffer(poses, tint, LightTexture.FULL_BRIGHT, overlay, 1, 1, 1, 1);
    }

    @Unique
    private void lh_miracle_road$renderGemOutline(PoseStack poses, MultiBufferSource buffers, int overlay,
                                                 int[] colors, Matrix4f viewToModel) {
        Vector3f scale = poses.last().pose().getScale(new Vector3f());
        float thickness = (0.2F / 16.0F) * Math.max(scale.x, Math.max(scale.y, scale.z));

        var outline = buffers.getBuffer(ItemOutlineRenderType.getTridentOutline());
        int index = 0;
        for (int y = -1; y <= 1; y++) {
            for (int x = -1; x <= 1; x++) {
                if (x == 0 && y == 0) continue;
                var vertices = ItemOutlineVertexConsumer.forModel(outline, colors[index++ % colors.length],
                        viewToModel, x * thickness, y * thickness);
                tridentModel.renderToBuffer(poses, vertices, LightTexture.FULL_BRIGHT, overlay, 1, 1, 1, 1);
            }
        }
    }
}
