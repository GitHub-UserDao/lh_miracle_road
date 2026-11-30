package dev.lhkongyu.lhmiracleroad.renderType;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.lhkongyu.lhmiracleroad.client.shaders.LHInternalShaders;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.TridentModel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

public class ItemOutlineRenderType extends RenderType {

    private static final double SHIMMER_PERIOD_MILLIS = 3200.0D;
    private static final ShaderStateShard RENDERTYPE_ITEM_OUTLINE = new ShaderStateShard(LHInternalShaders::getRenderTypeItemOutline);
    private static final TexturingStateShard OUTLINE_SHIMMER = new TexturingStateShard(
            "lh_item_outline_shimmer", () -> setupLayer(false), () -> {});
    private static final TexturingStateShard SURFACE_TINT = new TexturingStateShard(
            "lh_item_surface_tint", () -> setupLayer(true), () -> {});

    private static final RenderType OUTLINE = createLayer("lh_item_outline", InventoryMenu.BLOCK_ATLAS, false);
    private static final RenderType TRIDENT_OUTLINE = createLayer("lh_trident_outline", TridentModel.TEXTURE, false);
    private static final RenderType TINT = createLayer("lh_item_tint", InventoryMenu.BLOCK_ATLAS, true);
    private static final RenderType TRIDENT_TINT = createLayer("lh_trident_tint", TridentModel.TEXTURE, true);

    public ItemOutlineRenderType(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, Runnable setupState, Runnable clearState) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
    }

    public static RenderType getRenderType() {
        return OUTLINE;
    }

    public static RenderType getTridentOutline() {
        return TRIDENT_OUTLINE;
    }

    public static RenderType getTintRenderType() {
        return TINT;
    }

    public static RenderType getTridentTint() {
        return TRIDENT_TINT;
    }

    private static RenderType createLayer(String name, ResourceLocation texture, boolean tint) {
        return create(name, DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, true,
                CompositeState.builder()
                        .setShaderState(RENDERTYPE_ITEM_OUTLINE)
                        .setTextureState(new TextureStateShard(texture, false, false))
                        .setTexturingState(tint ? SURFACE_TINT : OUTLINE_SHIMMER)
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setDepthTestState(tint ? EQUAL_DEPTH_TEST : LEQUAL_DEPTH_TEST)
                        .setCullState(NO_CULL)
                        .setLightmapState(NO_LIGHTMAP)
                        .setOverlayState(NO_OVERLAY)
                        .setWriteMaskState(COLOR_WRITE)
                        .createCompositeState(false));
    }

    private static void setupLayer(boolean tint) {
        var shader = LHInternalShaders.getRenderTypeItemOutline();
        if (shader == null) return;
        var options = Minecraft.getInstance().options;
        double speed = options.glintSpeed().get() * 2.0D;
        float strength = options.glintStrength().get().floatValue();
        float phase = (float) ((Util.getMillis() * speed % SHIMMER_PERIOD_MILLIS) / SHIMMER_PERIOD_MILLIS);
        shader.safeGetUniform("OutlinePhase").set(phase);
        shader.safeGetUniform("OutlineStrength").set(speed > 0.0D ? strength : 0.0F);
        shader.safeGetUniform("SurfaceTint").set(tint ? 0.24F * strength : -1.0F);
    }
}
