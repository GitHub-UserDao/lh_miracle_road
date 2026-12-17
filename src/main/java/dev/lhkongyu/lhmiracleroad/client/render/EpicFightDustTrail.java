package dev.lhkongyu.lhmiracleroad.client.render;

import com.mojang.logging.LogUtils;
import dev.lhkongyu.lhmiracleroad.items.dust.DustInfusion;
import dev.lhkongyu.lhmiracleroad.registry.GemVisualRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Field;
import java.util.List;

/** Uses the same interpolated world positions as Epic Fight's blade ribbon. */
public final class EpicFightDustTrail {
    private static final EpicFightDustTrail NONE = new EpicFightDustTrail(null, null, null, false);
    private static boolean unsupported;
    private final LivingEntity owner;
    private final InteractionHand hand;
    private final Object visibleEdges;
    private final boolean useStart;
    private Vec3 last;
    private GemVisualRegistry.BladePattern pattern;
    private int emitted;

    private EpicFightDustTrail(LivingEntity owner, InteractionHand hand, Object visibleEdges, boolean useStart) {
        this.owner = owner;
        this.hand = hand;
        this.visibleEdges = visibleEdges;
        this.useStart = useStart;
    }

    // Resolve optional types once per trail. 20.14 split animated and projectile trails.
    public static EpicFightDustTrail bind(Object trail) {
        if (unsupported) return NONE;
        try {
            Class<?> type = trail.getClass();
            boolean modern = false;
            while (type != null && !type.getName().equals("yesman.epicfight.client.particle.TrailParticle")) {
                if (type.getName().equals("yesman.epicfight.client.particle.AnimationTrailParticle")) {
                    modern = true;
                    type = type.getSuperclass();
                    break;
                }
                type = type.getSuperclass();
            }
            if (type == null) return NONE;
            Object patch = read(type, trail, modern ? "owner" : "entitypatch");
            if (patch == null || !(patch.getClass().getMethod("getOriginal").invoke(patch) instanceof LivingEntity entity)
                    || entity.level() != Minecraft.getInstance().level) return NONE;
            Object info = read(type, trail, "trailInfo");
            if (info == null) return NONE;
            Object hand = read(info.getClass(), info, "hand");
            Vec3 start = (Vec3) read(info.getClass(), info, "start");
            Vec3 end = (Vec3) read(info.getClass(), info, "end");
            if (start == null || end == null) return NONE;
            // Some resource packs define the outer edge first.
            return new EpicFightDustTrail(entity, hand instanceof InteractionHand h ? h : InteractionHand.MAIN_HAND,
                    read(type, trail, modern ? "trailEdges" : "visibleTrailEdges"),
                    start.lengthSqr() > end.lengthSqr());
        } catch (ReflectiveOperationException | RuntimeException e) {
            unsupported = true;
            LogUtils.getLogger().warn("Epic Fight trail format unsupported, disabling blade dust", e);
            return NONE;
        }
    }

    private static Object read(Class<?> type, Object instance, String name) throws ReflectiveOperationException {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(instance);
    }

    public void emit(List<Vec3> starts, List<Vec3> ends, List<?> destination) {
        // Epic Fight also samples hidden edges during windup and recovery.
        if (owner == null || destination != visibleEdges || owner.isRemoved()) return;
        var level = Minecraft.getInstance().level;
        if (level == null || level != owner.level()) return;
        var coating = DustInfusion.getActive(owner.getItemInHand(hand), level.getGameTime());
        if (coating == null) return;
        var current = GemVisualRegistry.getBladePattern(coating.type().gem());
        if (current == null) return;
        if (current != pattern) {
            pattern = current;
            emitted = 0;
            last = null;
        }
        List<Vec3> tips = useStart ? starts : ends;
        List<Vec3> innerEdges = useStart ? ends : starts;
        boolean paired = pattern.mode() == GemVisualRegistry.BladeMode.PAIRED;
        int samples = Math.min(pattern.maxSamples(), paired ? (tips.size() + 1) / 2 : tips.size());
        for (int i = 1; i <= samples; i++) {
            int index = i * tips.size() / samples - 1;
            Vec3 point = tips.get(index);
            if (!Double.isFinite(point.lengthSqr()) || point.distanceToSqr(owner.position()) > 256) continue;
            if (last != null && last.distanceToSqr(point) < pattern.spacing() * pattern.spacing()) continue;
            // Always show the first burst, then leave irregular gaps along the swing.
            if (pattern.mode() == GemVisualRegistry.BladeMode.SPARSE && emitted > 0
                    && level.random.nextFloat() >= 0.45F) continue;
            level.addParticle(pattern.particleAt(emitted++), point.x, point.y, point.z, 0, 0.008, 0);
            if (pattern.mode() == GemVisualRegistry.BladeMode.SPRAY && (emitted & 1) == 1) {
                // Use the blade's side of the wielder even during a full spin.
                Vec3 previous = index > 0 ? tips.get(index - 1) : last;
                Vec3 motion = previous == null ? Vec3.ZERO : point.subtract(previous);
                Vec3 swing = Double.isFinite(motion.lengthSqr()) ? motion.normalize() : Vec3.ZERO;
                Vec3 offset = point.subtract(owner.position());
                Vec3 outward = new Vec3(offset.x, 0, offset.z).normalize();
                if (outward.lengthSqr() == 0) outward = new Vec3(swing.x, 0, swing.z).normalize();
                double speed = 0.09 + level.random.nextDouble() * 0.06;
                double lift = 0.025 + level.random.nextDouble() * 0.04;
                Vec3 velocity = outward.scale(speed).add(0, lift + swing.y * 0.075, 0);
                level.addParticle(pattern.second().get(), point.x, point.y, point.z, velocity.x, velocity.y, velocity.z);
            }
            if (paired && index < innerEdges.size()) {
                // Offset along the blade, independent of swing direction and camera angle.
                Vec3 towardGrip = innerEdges.get(index).subtract(point);
                double length = towardGrip.length();
                Vec3 inner = length > 0.001 && Double.isFinite(length)
                        ? point.add(towardGrip.scale(Math.min(0.35, 0.10 / length)))
                        : point.add(0, -0.10, 0);
                level.addParticle(pattern.second().get(), inner.x, inner.y, inner.z, 0, 0.008, 0);
            }
            last = point;
        }
    }
}
