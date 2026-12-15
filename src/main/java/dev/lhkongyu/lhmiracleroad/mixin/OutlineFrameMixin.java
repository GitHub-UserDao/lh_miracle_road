package dev.lhkongyu.lhmiracleroad.mixin;

import dev.lhkongyu.lhmiracleroad.renderType.DeferredItemOutlines;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class OutlineFrameMixin {
    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void lh_miracle_road$beginLevel(CallbackInfo ci) {
        DeferredItemOutlines.beginLevel();
    }

    // Oculus redirects renderHandsWithItems. Target the following lightmap call so the
    // vanilla hand batch is finished but fire, water and suffocation overlays haven't run.
    @Inject(method = "renderItemInHand", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LightTexture;turnOffLightLayer()V"), require = 0)
    private void lh_miracle_road$finishHands(CallbackInfo ci) {
        DeferredItemOutlines.flush();
    }

    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void lh_miracle_road$endLevel(CallbackInfo ci) {
        DeferredItemOutlines.endLevel();
    }
}
