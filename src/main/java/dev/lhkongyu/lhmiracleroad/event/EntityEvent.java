package dev.lhkongyu.lhmiracleroad.event;

import dev.lhkongyu.lhmiracleroad.LHMiracleRoad;
import dev.lhkongyu.lhmiracleroad.capability.PlayerCurioProvider;
import dev.lhkongyu.lhmiracleroad.config.LHMiracleRoadConfig;
import dev.lhkongyu.lhmiracleroad.entity.player.PlayerSoulEntity;
import dev.lhkongyu.lhmiracleroad.items.curio.bracelet.AbyssbindBracelet;
import dev.lhkongyu.lhmiracleroad.items.curio.talisman.HeartOfBloodLust;
import dev.lhkongyu.lhmiracleroad.packet.AbyssbindActivatePacket;
import dev.lhkongyu.lhmiracleroad.packet.PlayerChannel;
import dev.lhkongyu.lhweaponstrengthen.registry.ParticleRegistry;
import dev.lhkongyu.lhmiracleroad.tool.LHMiracleRoadTool;
import dev.lhkongyu.lhweaponstrengthen.tool.particle.ParticleTool;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = LHMiracleRoad.MODID,bus = Mod.EventBusSubscriber.Bus.FORGE)
public class EntityEvent {
    @SubscribeEvent
    public static void killMob(LivingDeathEvent event){
        LivingEntity entity = event.getEntity();
        LivingEntity credit = entity.getKillCredit();
        if (credit instanceof Player player) {
            player.getCapability(PlayerCurioProvider.PLAYER_CURIO_PROVIDER).ifPresent(playerCurio -> {
                if (playerCurio.isEquipHunterMark()){
                    playerCurio.addHunterMarkKillAmount();
                }

                if (playerCurio.isEquipHeartOfBloodLust()){
                    HeartOfBloodLust.killRestoreHp(player);
                }
            });
        }

        if (entity instanceof ServerPlayer player){
            if (AbyssbindBracelet.getIsEquipAbyssbindBracelet(player)){
                // 消耗饰品
                AbyssbindBracelet.consume(player);
                // 取消死亡并回血
                event.setCanceled(true);
                player.setHealth(player.getMaxHealth() * 0.3f);
                // 清除负面效果
                List<MobEffectInstance> list = new ArrayList<>(player.getActiveEffects());
                for (MobEffectInstance effect : list) {
                    if (effect.getEffect().isBeneficial())
                        continue;
                    player.removeEffect(effect.getEffect());
                }
                player.setTicksFrozen(0);
                player.clearFire();

                //生命回复2、抗火、伤害吸收1
                player.addEffect(new MobEffectInstance(
                        MobEffects.REGENERATION,
                        20 * 5,
                        1
                ));
                player.addEffect(new MobEffectInstance(
                        MobEffects.FIRE_RESISTANCE,
                        20 * 5,
                        0
                ));
                player.addEffect(new MobEffectInstance(
                        MobEffects.ABSORPTION,
                        20 * 60,
                        0
                ));

                // 传送回重生点
                LHMiracleRoadTool.teleportToRespawn(player);
                ParticleTool.nearbyPlayers(player.level(), player.getX(), player.getY(), player.getZ()).forEach(serverPlayer -> {
                    for (int i = 0; i < 40; i++) {
                        ((ServerLevel)player.level()).sendParticles(
                                serverPlayer,
                                (SimpleParticleType) ParticleRegistry.DARK.get(),
                                true,
                                serverPlayer.getRandomX(0.5), serverPlayer.getRandomY(),
                                serverPlayer.getRandomZ(0.5),
                                1, 0, 0.15, 0, 0.075);
                    }
                });
                PlayerChannel.sendToClient(new AbyssbindActivatePacket(), player);
            }else {
                if (LHMiracleRoadConfig.COMMON.SOUL_LOSS_COUNT.get() >= 1 || LHMiracleRoadConfig.COMMON.SOUL_LOSS_COUNT.get() < 0)
                    return;
                Level level = player.level();
                if (LHMiracleRoadConfig.COMMON.DARK_SOUL.get()) {
                    PlayerSoulEntity oldSoul = LHMiracleRoadTool.SOUL_ENTITY_MAP.get(player.getUUID());
                    if (oldSoul != null && oldSoul.isAlive()) {
                        oldSoul.discard();
                    }
                }

                PlayerSoulEntity playerSoulEntity = new PlayerSoulEntity(level, player);
                playerSoulEntity.setPos(player.position().add(0, 1.5, 0));
                level.addFreshEntity(playerSoulEntity);
            }
        }
    }
}
