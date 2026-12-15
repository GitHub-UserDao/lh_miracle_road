package dev.lhkongyu.lhmiracleroad.mixin;

import dev.lhkongyu.lhmiracleroad.renderType.NightfallOutlines;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = {
        "com.hm.efn.client.renderer.RenderMurasama",
        "com.hm.efn.client.renderer.RenderFalchion",
        "com.hm.efn.client.renderer.RenderYamato_DMC",
        "com.hm.efn.client.renderer.RenderMortalBlade"
}, remap = false)
public abstract class NightfallVariantMixin {
    // These renderers select the base texture locally depending on the current animation.
    @ModifyVariable(method = "renderItemInHand", at = @At(value = "INVOKE", ordinal = 0,
            target = NightfallOutlines.DRAW_MESH, shift = At.Shift.AFTER), ordinal = 0, require = 0)
    private ResourceLocation lh_miracle_road$held(ResourceLocation texture, ItemStack stack, @Coerce Object patch,
                                                  InteractionHand hand, @Coerce Object[] matrices, MultiBufferSource buffers) {
        NightfallOutlines.finish(buffers, texture);
        return texture;
    }

    @ModifyVariable(method = "renderAnimationItem", at = @At(value = "INVOKE", ordinal = 0,
            target = NightfallOutlines.DRAW_MESH, shift = At.Shift.AFTER), ordinal = 0, require = 0)
    private ResourceLocation lh_miracle_road$animated(ResourceLocation texture, @Coerce Object patch,
                                                      @Coerce Object[] matrices, MultiBufferSource buffers) {
        NightfallOutlines.finish(buffers, texture);
        return texture;
    }
}
