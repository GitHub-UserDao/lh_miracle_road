package dev.lhkongyu.lhmiracleroad.items.curio.bracelet;

import dev.lhkongyu.lhmiracleroad.config.curio.CurioConfig.Stat;
import dev.lhkongyu.lhmiracleroad.capability.PlayerCurioProvider;
import dev.lhkongyu.lhmiracleroad.registry.EffectRegistry;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

public class HunterMark {

    public static final int HUNTER_MARK_MAX_ADDITION = 200;

    public static void setHunterMark(LivingEntity livingEntity, boolean isVigilanceRingDistant){
        if (livingEntity.tickCount % 20 != 0) return;
        livingEntity.getCapability(PlayerCurioProvider.PLAYER_CURIO_PROVIDER).ifPresent(playerCurio -> {
            playerCurio.setEquipHunterMark(isVigilanceRingDistant);
            int max = Stat.HUNTER_MARK_MAX_ADDITION.integer(livingEntity.level().isClientSide);
            var effect = EffectRegistry.HUNTER_MARK.get();
            var active = livingEntity.getEffect(effect);
            if (active != null && active.getAmplifier() >= max) livingEntity.removeEffect(effect);
            if (max > 0 && playerCurio.getHunterMarkKillAmount() > 0) {
                livingEntity.addEffect(new MobEffectInstance(effect, 300,
                        Math.min(playerCurio.getHunterMarkKillAmount(), max) - 1, false, false, true));
            }
        });
    }
}
