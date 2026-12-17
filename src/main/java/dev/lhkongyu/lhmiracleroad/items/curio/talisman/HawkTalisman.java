package dev.lhkongyu.lhmiracleroad.items.curio.talisman;

import dev.lhkongyu.lhmiracleroad.config.curio.CurioConfig.Stat;
import dev.lhkongyu.lhmiracleroad.capability.PlayerCurioProvider;
import net.minecraft.world.entity.LivingEntity;

public class HawkTalisman {

    public static final double AIR_DAMAGE = .2f;

    public static void equipHawkTalisman(LivingEntity livingEntity, boolean isEquipHawkTalisman){
        livingEntity.getCapability(PlayerCurioProvider.PLAYER_CURIO_PROVIDER).ifPresent(playerCurio -> {
            playerCurio.setEquipHawkTalisman(isEquipHawkTalisman);
        });
    }

    public static double damageMultiplier(LivingEntity source) {
        return source.onGround() ? 1.0 : 1.0 + Stat.HAWK_TALISMAN_AIR_DAMAGE.amount(source.level().isClientSide);
    }
}
