package dev.lhkongyu.lhmiracleroad.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.lhkongyu.lhmiracleroad.LHMiracleRoad;
import dev.lhkongyu.lhmiracleroad.client.particle.common.PhotonParticle;
import dev.lhkongyu.lhmiracleroad.client.particle.common.PhotonParticleOption;
import dev.lhkongyu.lhmiracleroad.packet.DustCoatingAnimationMessage;
import dev.lhkongyu.lhmiracleroad.registry.GemVisualRegistry;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import static dev.lhkongyu.lhmiracleroad.items.dust.HandAppliedDustItem.COATING_TICKS;
import static dev.lhkongyu.lhmiracleroad.items.dust.HandAppliedDustItem.LOWER_TICKS;
import static dev.lhkongyu.lhmiracleroad.items.dust.HandAppliedDustItem.RAISE_TICKS;
import static dev.lhkongyu.lhmiracleroad.items.dust.HandAppliedDustItem.SWEEP_TICKS;

@Mod.EventBusSubscriber(modid = LHMiracleRoad.MODID, value = Dist.CLIENT)
public final class DustCoatingAnimation {
    private static final int PARTICLES_PER_BURST = 5;
    private static final double GRIP_HEIGHT = 10.0 / 16.0;
    private static final Map<Integer, Animation> ACTIVE = new HashMap<>();
    private static final Map<PlayerModel<?>, VanillaWeaponPose> VANILLA_WEAPON_POSES = new WeakHashMap<>();
    private static ClientLevel trackedLevel;

    private DustCoatingAnimation() {}

    public static void start(DustCoatingAnimationMessage message) {
        ClientLevel level = Minecraft.getInstance().level;
        switchLevel(level);
        if (level == null || !(level.getEntity(message.playerId()) instanceof Player player)
                || !player.getUUID().equals(message.playerUuid())) return;
        if (message.powder().isEmpty()) {
            ACTIVE.remove(player.getId());
            return;
        }

        ACTIVE.put(player.getId(), new Animation(message.playerUuid(), message.powderHand(),
                message.powder(), Item.byId(message.weaponId()), message.gem(),
                player.tickCount));
    }

    private static void switchLevel(@Nullable ClientLevel level) {
        if (trackedLevel == level) return;
        ACTIVE.clear();
        VANILLA_WEAPON_POSES.clear();
        trackedLevel = level;
    }

    @Nullable
    public static Frame frame(Player player, float partialTick) {
        if (trackedLevel == null || player.level() != trackedLevel) return null;
        Animation animation = ACTIVE.get(player.getId());
        return animation == null ? null : animation.frame(player, partialTick);
    }

    public static void poseModel(Player player, PlayerModel<?> model) {
        Frame frame = frame(player, Minecraft.getInstance().getFrameTime());
        if (frame == null) {
            VANILLA_WEAPON_POSES.remove(model);
            return;
        }
        HumanoidArm weaponArm = frame.powderArm().getOpposite();
        VANILLA_WEAPON_POSES.put(model, new VanillaWeaponPose(player, armRotation(model, weaponArm)));
        applyArm(model.rightArm, frame, HumanoidArm.RIGHT);
        applyArm(model.leftArm, frame, HumanoidArm.LEFT);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
    }

    public static Quaternionf weaponRotation(Player player, PlayerModel<?> model, HumanoidArm arm, float lift) {
        VanillaWeaponPose vanilla = VANILLA_WEAPON_POSES.get(model);
        Quaternionf rest = vanilla != null && vanilla.player() == player
                ? new Quaternionf(vanilla.rotation()) : armRotation(model, arm);
        return rest.slerp(Axis.YP.rotationDegrees(-side(arm) * 90.0F), lift);
    }

    private static Quaternionf armRotation(PlayerModel<?> model, HumanoidArm arm) {
        ModelPart part = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        return new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot);
    }

    private static void applyArm(ModelPart modelArm, Frame frame, HumanoidArm arm) {
        ArmPose pose = frame.armPose(arm);
        modelArm.xRot = blendRotation(modelArm.xRot, pose.pitch(), frame.lift());
        modelArm.yRot = blendRotation(modelArm.yRot, pose.yaw(), frame.lift());
        modelArm.zRot = blendRotation(modelArm.zRot, pose.roll(), frame.lift());
    }

    private static float blendRotation(float original, float target, float weight) {
        float delta = Mth.wrapDegrees((target - original) * Mth.RAD_TO_DEG);
        return original + delta * Mth.DEG_TO_RAD * weight;
    }

    @SubscribeEvent
    public static void renderHands(RenderHandEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;
        AbstractClientPlayer player = minecraft.player;
        Frame frame = frame(player, event.getPartialTick());
        if (frame == null || !(minecraft.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) {
            return;
        }

        event.setCanceled(true);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        renderFirstPersonArm(minecraft, player, renderer.getModel(), frame, HumanoidArm.RIGHT, event);
        renderFirstPersonArm(minecraft, player, renderer.getModel(), frame, HumanoidArm.LEFT, event);
    }

    private static void renderFirstPersonArm(Minecraft minecraft, AbstractClientPlayer player,
                                             PlayerModel<AbstractClientPlayer> model, Frame frame,
                                             HumanoidArm arm, RenderHandEvent event) {
        boolean right = arm == HumanoidArm.RIGHT;
        float side = side(arm);
        Vec3 grip = frame.firstPersonGrip(arm);
        PoseStack poses = event.getPoseStack();
        MultiBufferSource buffers = event.getMultiBufferSource();
        int light = event.getPackedLight();
        poses.pushPose();
        try {
            poses.translate(grip.x, grip.y, grip.z);
            if (!player.isInvisible()) {
                poses.pushPose();
                try {
                    poses.mulPose(Axis.ZP.rotationDegrees(side * 28.0F));
                    poses.mulPose(Axis.XP.rotationDegrees(-35.0F));
                    poses.translate(side * 0.06, -GRIP_HEIGHT, 0.03);
                    var skin = player.getSkinTextureLocation();
                    renderArmPart(right ? model.rightArm : model.leftArm, poses, buffers, RenderType.entitySolid(skin), light);
                    if (player.isModelPartShown(right ? PlayerModelPart.RIGHT_SLEEVE : PlayerModelPart.LEFT_SLEEVE)) {
                        renderArmPart(right ? model.rightSleeve : model.leftSleeve, poses, buffers,
                                RenderType.entityTranslucent(skin), light);
                    }
                } finally {
                    poses.popPose();
                }
            }

            ItemStack item = frame.stack(arm);
            if (item.isEmpty()) return;
            if (frame.isPowderArm(arm)) {
                poses.mulPose(Axis.ZP.rotationDegrees(-side * 24.0F * frame.lift()));
            } else {
                // Counter the handheld model's first-person yaw so the blade's face points at the camera.
                var flatWeapon = Axis.ZP.rotationDegrees(right ? 110.0F : -70.0F).rotateY(Mth.HALF_PI);
                poses.mulPose(new Quaternionf().slerp(flatWeapon, frame.lift()));
            }
            ItemDisplayContext context = right ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                    : ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
            minecraft.getItemRenderer().renderStatic(player, item, context, !right, poses, buffers,
                    player.level(), light, OverlayTexture.NO_OVERLAY, player.getId() + context.ordinal());
        } finally {
            poses.popPose();
        }
    }

    private static void renderArmPart(ModelPart arm, PoseStack poses, MultiBufferSource buffers, RenderType type, int light) {
        var saved = arm.storePose();
        boolean wasVisible = arm.visible;
        try {
            arm.setPos(0.0F, 0.0F, 0.0F);
            arm.setRotation(0.0F, 0.0F, 0.0F);
            arm.visible = true;
            arm.render(poses, buffers.getBuffer(type), light, OverlayTexture.NO_OVERLAY);
        } finally {
            arm.setPos(saved.x, saved.y, saved.z);
            arm.setRotation(saved.xRot, saved.yRot, saved.zRot);
            arm.visible = wasVisible;
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        switchLevel(level);
        if (level == null || minecraft.isPaused()) return;
        for (var iterator = ACTIVE.entrySet().iterator(); iterator.hasNext();) {
            var entry = iterator.next();
            Animation animation = entry.getValue();
            if (!(level.getEntity(entry.getKey()) instanceof Player player)) {
                iterator.remove();
                continue;
            }
            Frame frame = animation.frame(player, 0.0F);
            if (frame == null) {
                iterator.remove();
                continue;
            }
            int tick = player.tickCount - animation.startTick();
            if (tick >= RAISE_TICKS && tick < RAISE_TICKS + SWEEP_TICKS && (tick - RAISE_TICKS) % 2 == 0) {
                emitDust(minecraft, player, frame, GemVisualRegistry.getRenderColor(animation.gem(), Util.getMillis()));
            }
        }
    }

    private static void emitDust(Minecraft minecraft, Player player, Frame frame, int color) {
        if (color == 0) return;
        Vec3 origin = player == minecraft.player && minecraft.options.getCameraType().isFirstPerson()
                ? firstPersonWorldGrip(player, frame) : thirdPersonWorldGrip(player, frame);
        var random = player.getRandom();
        var option = new PhotonParticleOption((color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F,
                (color & 255) / 255.0F, 0.1F, 0);
        for (int i = 0; i < PARTICLES_PER_BURST; i++) {
            double x = origin.x + (random.nextDouble() - 0.5) * 0.09;
            double y = origin.y - 0.035 + (random.nextDouble() - 0.5) * 0.035;
            double z = origin.z + (random.nextDouble() - 0.5) * 0.09;
            var particle = minecraft.particleEngine.createParticle(option, x, y, z,
                    (random.nextDouble() - 0.5) * 0.026, -0.014 - random.nextDouble() * 0.013,
                    (random.nextDouble() - 0.5) * 0.026);
            if (particle instanceof PhotonParticle photon) photon.makeFallingDust();
        }
    }

    private static Vec3 firstPersonWorldGrip(Player player, Frame frame) {
        Vec3 grip = frame.firstPersonGrip(frame.powderArm());
        Vec3 forward = player.getViewVector(1.0F);
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        Vec3 right = new Vec3(-Mth.cos(yaw), 0.0, -Mth.sin(yaw));
        Vec3 up = right.cross(forward);
        return player.getEyePosition().add(right.scale(grip.x)).add(up.scale(grip.y)).add(forward.scale(-grip.z));
    }

    private static Vec3 thirdPersonWorldGrip(Player player, Frame frame) {
        HumanoidArm arm = frame.powderArm();
        ArmPose pose = frame.armPose(arm);
        float side = side(arm);
        Vector3f offset = new Vector3f(-side / 16.0F, (float) GRIP_HEIGHT, -0.125F);
        new Quaternionf().rotationZYX(pose.roll(), pose.yaw(), pose.pitch()).transform(offset);
        double x = -side * 5.0 / 16.0 + offset.x;
        double y = (player.isCrouching() ? 5.2 : 2.0) / 16.0 + offset.y;
        Vec3 relative = new Vec3(-x, 1.501 - y, offset.z).scale(0.9375)
                .yRot((180.0F - player.yBodyRot) * Mth.DEG_TO_RAD);
        return player.position().add(relative).add(0.0, player.isCrouching() ? -0.125 : 0.0, 0.0);
    }

    private static float smooth(float fraction) {
        float bounded = Mth.clamp(fraction, 0.0F, 1.0F);
        return bounded * bounded * (3.0F - 2.0F * bounded);
    }

    public static float side(HumanoidArm arm) {
        return arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
    }

    private record ArmPose(float pitch, float yaw, float roll) {}

    private record VanillaWeaponPose(Player player, Quaternionf rotation) {}

    public record Frame(HumanoidArm powderArm, ItemStack powder, ItemStack weapon, float lift, float stroke) {
        public boolean isPowderArm(HumanoidArm arm) {
            return arm == powderArm;
        }

        public ItemStack stack(HumanoidArm arm) {
            return isPowderArm(arm) ? powder : weapon;
        }

        private ArmPose armPose(HumanoidArm arm) {
            float side = side(arm);
            boolean powder = isPowderArm(arm);
            double x = side * (powder ? Mth.lerp(stroke, 0.52F, -0.24F) : 0.18);
            double y = powder ? Mth.lerp(stroke, -0.24F, -0.075F) : -0.26;
            double forward = 0.54;
            if (powder) {
                // Sweep by turning the shoulder, keeping the arm's roll fixed across the centerline.
                return new ArmPose((float) -Math.atan2(Math.hypot(x, forward), y),
                        (float) Math.atan2(-x, forward), 0.0F);
            }
            return new ArmPose((float) Math.atan2(-forward, Math.hypot(x, y)), 0.0F, (float) Math.atan2(-x, y));
        }

        private Vec3 firstPersonGrip(HumanoidArm arm) {
            float side = side(arm);
            boolean powder = isPowderArm(arm);
            double x = side * (powder ? Mth.lerp(stroke, -0.15F, 0.54F) : 0.19);
            double y = powder ? Mth.lerp(stroke, 0.14F, 0.07F) : 0.12;
            return new Vec3(side * 0.56, -0.52, -0.72).lerp(new Vec3(x, y, powder ? -0.79 : -0.9), lift);
        }
    }

    private record Animation(UUID uuid, InteractionHand powderHand, ItemStack powder, Item weapon, String gem, int startTick) {
        @Nullable
        Frame frame(Player player, float partialTick) {
            float age = player.tickCount - startTick + partialTick;
            if (!uuid.equals(player.getUUID()) || age < 0.0F || age >= COATING_TICKS || !player.isAlive()
                    || player.isSpectator() || player.isUsingItem()) return null;

            InteractionHand weaponHand = powderHand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            ItemStack heldWeapon = player.getItemInHand(weaponHand);
            ItemStack heldPowder = player.getItemInHand(powderHand);
            if (!heldWeapon.is(weapon) || (!heldPowder.isEmpty() && !heldPowder.is(powder.getItem()))) return null;

            HumanoidArm arm = powderHand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
            float lift = smooth(age / RAISE_TICKS) * smooth((COATING_TICKS - age) / LOWER_TICKS);
            float stroke = smooth((age - RAISE_TICKS) / SWEEP_TICKS);
            return new Frame(arm, powder, heldWeapon, lift, stroke);
        }
    }
}
