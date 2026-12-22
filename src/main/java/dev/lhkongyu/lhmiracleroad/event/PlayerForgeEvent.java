package dev.lhkongyu.lhmiracleroad.event;

import dev.lhkongyu.lhweaponstrengthen.api.*;


import com.google.common.collect.Maps;
import dev.lhkongyu.lhmiracleroad.LHMiracleRoad;
import dev.lhkongyu.lhweaponstrengthen.attributes.LHWeaponStrengthenAttributes;
import dev.lhkongyu.lhmiracleroad.capability.PlayerCurioProvider;
import dev.lhkongyu.lhmiracleroad.capability.PlayerOccupationAttribute;
import dev.lhkongyu.lhmiracleroad.capability.PlayerOccupationAttributeProvider;
import dev.lhkongyu.lhmiracleroad.config.LHMiracleRoadConfig;
import dev.lhkongyu.lhmiracleroad.entity.player.PlayerSoulEntity;
import dev.lhkongyu.lhweaponstrengthen.generator.SpellDamageTypes;
import dev.lhkongyu.lhmiracleroad.items.curio.talisman.ConsecratedCombatPlume;
import dev.lhkongyu.lhmiracleroad.items.curio.talisman.HawkTalisman;
import dev.lhkongyu.lhmiracleroad.items.curio.talisman.HuntingBowTalisman;
import dev.lhkongyu.lhmiracleroad.tool.ItemPunishmentTool;
import dev.lhkongyu.lhmiracleroad.tool.LHMiracleRoadTool;
import dev.lhkongyu.lhmiracleroad.tool.PlayerAttributeTool;
import dev.lhkongyu.lhmiracleroad.tool.SoulAmounts;
import dev.lhkongyu.lhmiracleroad.tool.SyncTool;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.math.RoundingMode;
import java.util.Map;
import java.util.Optional;

/**
 * player event 玩家事件
 */
@Mod.EventBusSubscriber(modid = LHMiracleRoad.MODID,bus = Mod.EventBusSubscriber.Bus.FORGE)
public class PlayerForgeEvent {

    /**
     * 玩家克隆时触发
     * 重生触发克隆事件和末地回归时触发克隆事件
     * @param event
     */
    @SubscribeEvent
    public static void playerClone(PlayerEvent.Clone event) {
        Player oldPlayer = event.getOriginal();
        oldPlayer.reviveCaps();

        Optional<PlayerOccupationAttribute> optionalPlayerOccupationAttribute = oldPlayer.getCapability(PlayerOccupationAttributeProvider.PLAYER_OCCUPATION_ATTRIBUTE_PROVIDER).resolve();
        if (optionalPlayerOccupationAttribute.isEmpty()) return;
        PlayerOccupationAttribute optional = optionalPlayerOccupationAttribute.get();

        event.getEntity().getCapability(PlayerOccupationAttributeProvider.PLAYER_OCCUPATION_ATTRIBUTE_PROVIDER).ifPresent(playerOccupationAttribute -> {
            playerOccupationAttribute.setOccupationLevel(optional.getOccupationLevel());
            playerOccupationAttribute.setInitialOccupationLevel(optional.getInitialOccupationLevel());
            playerOccupationAttribute.setOccupationExperience(optional.getOccupationExperience());
            playerOccupationAttribute.setOccupationId(optional.getOccupationId());
            playerOccupationAttribute.setAttributeModifier(optional.getAttributeModifier());
            playerOccupationAttribute.setOccupationAttributeLevel(optional.getOccupationAttributeLevel());
            playerOccupationAttribute.setCurioAttributeLevel(Maps.newHashMap(optional.getCurioAttributeLevel()));
            playerOccupationAttribute.setEmpiricalCalculationFormula(optional.getEmpiricalCalculationFormula());
            playerOccupationAttribute.setAttributeMaxLevel(optional.getAttributeMaxLevel());
            playerOccupationAttribute.setMaxLevel(optional.getMaxLevel());
            playerOccupationAttribute.setPoints(optional.getPoints());

            SyncTool.synchronizationClient(playerOccupationAttribute, (ServerPlayer) oldPlayer);
        });
        oldPlayer.invalidateCaps();
    }

    /**
     * 玩家重生事件
     * @param event
     */
    @SubscribeEvent
    public static void playerRespawnEvent(PlayerEvent.PlayerRespawnEvent event){
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        player.getCapability(PlayerOccupationAttributeProvider.PLAYER_OCCUPATION_ATTRIBUTE_PROVIDER).ifPresent(playerOccupationAttribute -> {
            againAttachAttribute(playerOccupationAttribute,player);
            playerOccupationAttribute.queueCurioPenaltyRefresh();
            ItemPunishmentTool.refreshPenalties(player, playerOccupationAttribute);
            long retained = SoulAmounts.scale(playerOccupationAttribute.getOccupationExperience(),
                    LHMiracleRoadConfig.COMMON.SOUL_LOSS_COUNT.get(), RoundingMode.DOWN);
            playerOccupationAttribute.setOccupationExperience(retained);
            SyncTool.synchronizationClient(playerOccupationAttribute, player);
        });
    }

    /**
     * 切换维度事件
     * @param event
     */
    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        Player player = event.getEntity();
        Optional<PlayerOccupationAttribute> playerOccupationAttribute = event.getEntity().getCapability(PlayerOccupationAttributeProvider.PLAYER_OCCUPATION_ATTRIBUTE_PROVIDER).resolve();
        if (playerOccupationAttribute.isEmpty()) return;
        SyncTool.synchronizationClient(playerOccupationAttribute.get(), (ServerPlayer) player);
    }

    /**
     * 玩家登录事件
     * @param event
     */
    @SubscribeEvent
    public static void playerLoggedInEvent(PlayerEvent.PlayerLoggedInEvent event){
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var data = player.getCapability(PlayerOccupationAttributeProvider.PLAYER_OCCUPATION_ATTRIBUTE_PROVIDER)
                .resolve().orElse(null);
        if (data == null) {
            SyncTool.synchronizationSoul(0, player, 0);
            return;
        }
        data.setCurioAttributeLevel(Maps.newHashMap());
        data.queueCurioPenaltyRefresh();
        if (data.getOccupationId() != null && !data.getOccupationId().isBlank()) {
            PlayerAttributeTool.restoreConfiguredOccupation(player, data);
        }
        SyncTool.synchronizationClient(data, player);
        ItemPunishmentTool.refreshPenalties(player, data);
    }

    //交互事件
    @SubscribeEvent
    public static void onRightClickEntity(PlayerInteractEvent.EntityInteract event) {
        if (!event.getLevel().isClientSide()) {
            Entity target = event.getTarget();
            Player player = event.getEntity();

            if (target instanceof PlayerSoulEntity soulEntity) {
                soulEntity.getSoul(player,event.getLevel());
                player.swing(event.getHand()); // 播放玩家挥手动画
            }
        }
    }

    private static void againAttachAttribute(PlayerOccupationAttribute playerOccupationAttribute,Player player){
        if (playerOccupationAttribute.getOccupationId() != null) {
            Map<String, AttributeModifier> modifierMap = playerOccupationAttribute.getAttributeModifier();
            if (modifierMap == null || modifierMap.isEmpty()) return;

            player.getAttribute(LHWeaponStrengthenAttributes.BURDEN).setBaseValue(LHMiracleRoadConfig.COMMON.INIT_BURDEN.get());
            for (String key : modifierMap.keySet()) {
                Attribute attribute = LHMiracleRoadTool.stringConversionAttribute(key);
                AttributeInstance instance = attribute == null ? null : player.getAttribute(attribute);
                if (instance == null) continue;

                AttributeModifier modifier = modifierMap.get(key);
                if (instance.getModifier(modifier.getId()) == null) instance.addTransientModifier(modifier);
                if (attribute.getDescriptionId().equals(Attributes.MAX_HEALTH.getDescriptionId())){
                    player.setHealth((float) instance.getValue());
                }
            }
            SyncTool.synchronizationClient(playerOccupationAttribute, (ServerPlayer) player);
        }
    }
    private static double curioMultiplier(Player player, LivingEntity target, DamageSource source) {
        return player.getCapability(PlayerCurioProvider.PLAYER_CURIO_PROVIDER).map(curio -> {
            double multiplier = 1.0;
            if (curio.isEquipHuntingBowTalisman() && source.getDirectEntity() instanceof Arrow) {
                multiplier *= HuntingBowTalisman.damageMultiplier(player, target);
            }
            if (curio.isEquipConsecratedCombatPlume()) multiplier *= ConsecratedCombatPlume.damageMultiplier(player);
            if (curio.isEquipHawkTalisman()) multiplier *= HawkTalisman.damageMultiplier(player);
            return multiplier;
        }).orElse(1.0);
    }

    private static void afterAttack(Player player, LivingDamageEvent event) {
            if (event.getSource().is(SpellDamageTypes.SOUL_MAGIC)) {
                Optional<PlayerOccupationAttribute> optional =
                        player.getCapability(PlayerOccupationAttributeProvider.PLAYER_OCCUPATION_ATTRIBUTE_PROVIDER).resolve();
                if (optional.isPresent()) {
                    PlayerOccupationAttribute playerOccupationAttribute = optional.get();
                    //获取基础灵魂伤害的 20倍灵魂数量
                    long pSoulStart = playerOccupationAttribute.getOccupationExperience();
                    playerOccupationAttribute.addOccupationExperience((long) (event.getAmount() * 20));
                    SyncTool.synchronizationSoul(playerOccupationAttribute.getOccupationExperience(), (ServerPlayer) player, pSoulStart);

                }
            }
        }
    private static void afterDefense(LivingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            player.getCapability(PlayerCurioProvider.PLAYER_CURIO_PROVIDER).ifPresent(playerCurio -> {
                if (playerCurio.isEquipConsecratedCombatPlume()){
                    ConsecratedCombatPlume.damageReduction(player, event);
                }
            });
        }
    }
    public static void connect() {
        CombatHooks.register(PlayerForgeEvent::curioMultiplier, PlayerForgeEvent::afterAttack, PlayerForgeEvent::afterDefense);
    }
}
