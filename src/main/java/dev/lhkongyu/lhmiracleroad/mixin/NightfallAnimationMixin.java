package dev.lhkongyu.lhmiracleroad.mixin;

import dev.lhkongyu.lhmiracleroad.renderType.NightfallOutlines;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "com.merlin204.avalon.entity.client.renderer.patch.item.RenderAnimationItem", remap = false)
public abstract class NightfallAnimationMixin {
    @Shadow @Final public ResourceLocation texture;

    // Only the first draw uses the base texture. Leave the emissive pass alone.
    @ModifyVariable(method = "renderAnimationItem", argsOnly = true, at = @At(value = "INVOKE", ordinal = 0,
            target = NightfallOutlines.DRAW_MESH, shift = At.Shift.AFTER), ordinal = 0, require = 0)
    private MultiBufferSource lh_miracle_road$outline(MultiBufferSource buffers) {
        return NightfallOutlines.finish(buffers, texture);
    }
}
