package dev.lhkongyu.lhmiracleroad.mixin;

import dev.lhkongyu.lhmiracleroad.client.render.EpicFightDustTrail;
import dev.lhkongyu.lhmiracleroad.config.LHMiracleRoadConfig;
import dev.lhkongyu.lhmiracleroad.data.ClientData;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Pseudo
@Mixin(targets = {
        "yesman.epicfight.client.particle.TrailParticle",
        "yesman.epicfight.client.particle.AbstractTrailParticle"
}, remap = false)
public abstract class EpicFightDustTrailMixin {
    @Unique private EpicFightDustTrail lhmiracleroad$dustTrail;

    @Inject(method = "makeTrailEdges(Ljava/util/List;Ljava/util/List;Ljava/util/List;)V",
            at = @At("TAIL"), require = 0)
    private void lhmiracleroad$emitDust(List<Vec3> starts, List<Vec3> ends, List<?> destination, CallbackInfo ci) {
        var rules = ClientData.getEquipmentRules();
        if (!(rules == null ? LHMiracleRoadConfig.COMMON.ENABLE_BLADE_TRAIL_PARTICLES.get()
                : rules.bladeTrailParticlesEnabled())) return;
        if (lhmiracleroad$dustTrail == null) {
            lhmiracleroad$dustTrail = EpicFightDustTrail.bind(this);
        }
        lhmiracleroad$dustTrail.emit(starts, ends, destination);
    }
}
