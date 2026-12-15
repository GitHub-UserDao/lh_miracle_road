package dev.lhkongyu.lhmiracleroad.mixin;

import dev.lhkongyu.lhmiracleroad.client.render.EpicFightCoatingPose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Both Epic Fight renderers sample this pose before computing the skinning matrices. */
@Pseudo
@Mixin(targets = "yesman.epicfight.api.client.animation.ClientAnimator", remap = false)
public abstract class EpicFightDustCoatingMixin {
    @Inject(method = "getPose(F)Lyesman/epicfight/api/animation/Pose;", at = @At("RETURN"), require = 0)
    private void lh_miracle_road$coat(float partialTick, CallbackInfoReturnable<Object> cir) {
        EpicFightCoatingPose.apply(this, cir.getReturnValue(), partialTick);
    }
}
