package dev.lhkongyu.lhmiracleroad.event;

import com.google.common.collect.Maps;
import dev.lhkongyu.lhmiracleroad.LHMiracleRoad;
import dev.lhkongyu.lhmiracleroad.abnormal.AbnormalTool;
import dev.lhkongyu.lhmiracleroad.abnormal.BlackFlameDamageSource;
import dev.lhkongyu.lhmiracleroad.attributes.AttributeInstanceAccess;
import dev.lhkongyu.lhmiracleroad.attributes.DamageResistance;
import dev.lhkongyu.lhmiracleroad.attributes.LHMiracleRoadAttributes;
import dev.lhkongyu.lhmiracleroad.capability.PlayerCurioProvider;
import dev.lhkongyu.lhmiracleroad.capability.PlayerOccupationAttribute;
import dev.lhkongyu.lhmiracleroad.capability.PlayerOccupationAttributeProvider;
import dev.lhkongyu.lhmiracleroad.config.LHMiracleRoadConfig;
import dev.lhkongyu.lhmiracleroad.entity.player.PlayerSoulEntity;
import dev.lhkongyu.lhmiracleroad.generator.SpellDamageTypes;
import dev.lhkongyu.lhmiracleroad.items.curio.talisman.ConsecratedCombatPlume;
import dev.lhkongyu.lhmiracleroad.items.curio.talisman.HawkTalisman;
import dev.lhkongyu.lhmiracleroad.items.curio.talisman.HuntingBowTalisman;
import dev.lhkongyu.lhmiracleroad.registry.ItemsRegistry;
import dev.lhkongyu.lhmiracleroad.tool.ItemPunishmentTool;
import dev.lhkongyu.lhmiracleroad.tool.LHMiracleRoadTool;
import dev.lhkongyu.lhmiracleroad.tool.PlayerAttributeTool;
import dev.lhkongyu.lhmiracleroad.tool.SoulAmounts;
import dev.lhkongyu.lhmiracleroad.tool.SyncTool;
import dev.lhkongyu.lhmiracleroad.tool.particle.ParticleTool;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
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

            player.getAttribute(LHMiracleRoadAttributes.BURDEN).setBaseValue(LHMiracleRoadConfig.COMMON.INIT_BURDEN.get());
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

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void damageAddition(LivingDamageEvent event) {
        if (event.isCanceled()) return;
        Entity directEntity = event.getSource().getEntity();
        LivingEntity target = event.getEntity();
        if (directEntity instanceof  Player player){
            ItemStack weapon = player.getMainHandItem();
            //魔法伤害加成
          if (LHMiracleRoadTool.isMagicDamageTypes(event.getSource())){
                AttributeInstance magicInstance = player.getAttribute(LHMiracleRoadAttributes.MAGIC_DAMAGE_ADDITION);
                if (magicInstance != null) {
                    var attribute = ((AttributeInstanceAccess) magicInstance);
                    float magnification = (float) attribute.lh_miracle_road$computeIncreasedValueForInitial(magicInstance.getBaseValue() > 0 ? 0 : 1);
                    float damage = event.getAmount() * magnification;
                    event.setAmount(damage);
                }
            }

            if (LHMiracleRoadTool.isMagic(event.getSource())){
                AttributeInstance magicInstance = player.getAttribute(LHMiracleRoadAttributes.MAGIC_ATTRIBUTE_DAMAGE);
                if (magicInstance != null) {
                    var attribute = ((AttributeInstanceAccess) magicInstance);
                    float damage = (float) attribute.lh_miracle_road$computeIncreasedValueForInitial(event.getAmount());
                    event.setAmount(damage);
                }
            }

            //饰品伤害加成
            player.getCapability(PlayerCurioProvider.PLAYER_CURIO_PROVIDER).ifPresent(playerCurio -> {
                if (playerCurio.isEquipHuntingBowTalisman() && event.getSource().getDirectEntity() instanceof Arrow){
                    HuntingBowTalisman.damageCount(player,target, event);
                }

                if (playerCurio.isEquipConsecratedCombatPlume()){
                    ConsecratedCombatPlume.damageCount(player, event);
                }

                if (playerCurio.isEquipHawkTalisman()){
                    event.setAmount(HawkTalisman.airDamageAdd(player,event.getAmount()));
                }

            });

            //伤害加成
            AttributeInstance attributeInstance = player.getAttribute(LHMiracleRoadAttributes.DAMAGE_ADDITION);
            if (attributeInstance != null) {
                float damage = (float) (event.getAmount() * attributeInstance.getValue());
                event.setAmount(damage);
            }

            //异常伤害加成
            AbnormalTool.setAbnormalDamage(event,player);


            //爆伤加成
            double criticalHitRate = player.getAttribute(LHMiracleRoadAttributes.CRITICAL_HIT_RATE).getValue();
            double criticalHitDamage = player.getAttribute(LHMiracleRoadAttributes.CRITICAL_HIT_DAMAGE).getValue();

            // 判断是否为原版暴击
            boolean critical =
                    player.fallDistance > 0.0F
                            && !player.onGround()
                            && !player.isInWater()
                            && !player.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS)
                            && !player.isPassenger();

            if (critical && !LHMiracleRoadTool.isMagicDamageTypes(event.getSource()) && !AbnormalTool.isAbnormalDamageTypes(event.getSource())){
                if (weapon.is(ItemsRegistry.HAMMER_IRON.get()) || weapon.is(ItemsRegistry.HAMMER_NETHERITE.get()) || weapon.is(ItemsRegistry.HAMMER_ANCIENT.get())) {
                    criticalHitDamage += 0.5;
                }
                float damage = (float) (event.getAmount() * (criticalHitDamage / 1.5f));
                event.setAmount(damage);
            }else if (LHMiracleRoadTool.percentageProbability(criticalHitRate) && !AbnormalTool.isAbnormalDamageTypes(event.getSource())) {
                float damage = (float) (event.getAmount() * criticalHitDamage);
                event.setAmount(damage);
                if (player instanceof ServerPlayer serverPlayer) {
                    ParticleTool.spawnCriticalHit(serverPlayer, target, event.getSource());
                    serverPlayer.serverLevel().playSound(null, target.getX(), target.getY(), target.getZ(),
                            SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.5F, 1.0F);
                }
            }

            if (event.getSource().is(SpellDamageTypes.FLAME_MAGIC) && !(event.getSource() instanceof BlackFlameDamageSource)) {
                AbnormalTool.attackAbnormalBurnBuildup(target, player,event.getAmount());
            }

            if (event.getSource().is(SpellDamageTypes.SOUL_MAGIC)) {
                Optional<PlayerOccupationAttribute> optional =
                        player.getCapability(PlayerOccupationAttributeProvider.PLAYER_OCCUPATION_ATTRIBUTE_PROVIDER).resolve();
                if (optional.isPresent()) {
                    PlayerOccupationAttribute playerOccupationAttribute = optional.get();
                    //获取基础灵魂伤害的 50倍灵魂数量
                    long pSoulStart = playerOccupationAttribute.getOccupationExperience();
                    playerOccupationAttribute.addOccupationExperience((long) (event.getAmount() * 50));
                    SyncTool.synchronizationSoul(playerOccupationAttribute.getOccupationExperience(), (ServerPlayer) player, pSoulStart);

                }
            }
        }

        event.setAmount(DamageResistance.reduce(target, event.getSource(), event.getAmount()));

        //玩家受到伤害最后计算
        if (target instanceof ServerPlayer player) {
            AttributeInstance attributeInstance = player.getAttribute(LHMiracleRoadAttributes.DAMAGE_REDUCTION);
            if (attributeInstance != null) {
                double damageReduction = Math.max(1 - attributeInstance.getValue() + 1,0.1);
                float damage = (float) (event.getAmount() * damageReduction);
                event.setAmount(damage);
            }
            //饰品伤害减免
            player.getCapability(PlayerCurioProvider.PLAYER_CURIO_PROVIDER).ifPresent(playerCurio -> {
                if (playerCurio.isEquipConsecratedCombatPlume()){
                    ConsecratedCombatPlume.damageReduction(player, event);
                }
            });
        }
    }

//    @SubscribeEvent
//    public static void onArrowLoose(ArrowLooseEvent event) {
//        Player player = event.getEntity();
//        AttributeInstance attr = player.getAttribute(LHMiracleRoadAttributes.BOW_MINING_SPEED);
//        if (attr != null) {
//            float speed = (float) attr.getValue();
//            event.setCharge((int) (event.getCharge() * speed));
//        }
//    }
}
