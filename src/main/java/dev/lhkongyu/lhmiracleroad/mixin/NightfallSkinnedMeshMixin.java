package dev.lhkongyu.lhmiracleroad.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.lhkongyu.lhmiracleroad.renderType.NightfallOutlines;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "yesman.epicfight.api.client.model.SkinnedMesh", remap = false)
public abstract class NightfallSkinnedMeshMixin {
    // Stop at the armature. The last parameter is Epic Fight's version-specific matrix array.
    @ModifyVariable(method = NightfallOutlines.DRAW, at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private MultiBufferSource lh_miracle_road$bind(MultiBufferSource source, PoseStack poses, MultiBufferSource buffers,
                                                 RenderType type, int light, float r, float g, float b, float a,
                                                 int overlay, @Coerce Object armature) {
        return source instanceof NightfallOutlines.Capture capture ? capture.bind(this, poses, armature) : source;
    }
}
