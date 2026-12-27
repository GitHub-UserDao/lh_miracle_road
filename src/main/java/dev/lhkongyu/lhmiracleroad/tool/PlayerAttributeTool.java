package dev.lhkongyu.lhmiracleroad.tool;

import dev.lhkongyu.lhweaponstrengthen.attributes.LHWeaponStrengthenAttributes;
import dev.lhkongyu.lhmiracleroad.capability.PlayerOccupationAttribute;
import dev.lhkongyu.lhmiracleroad.capability.PlayerOccupationAttributeProvider;
import dev.lhkongyu.lhmiracleroad.config.LHMiracleRoadConfig;
import dev.lhkongyu.lhmiracleroad.config.initItem.InitItemConfig;
import dev.lhkongyu.lhmiracleroad.config.occupation.Occupation;
import dev.lhkongyu.lhmiracleroad.config.occupation.OccupationAttribute;
import dev.lhkongyu.lhmiracleroad.config.occupation.OccupationConfig;
import dev.lhkongyu.lhmiracleroad.config.occupation.PointsReward;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PlayerAttributeTool {

    public static void initOccupation(ServerPlayer player, String occupationId) {
        Occupation configured = OccupationConfig.getOccupation(occupationId);
        if (configured == null) return;

        player.getCapability(PlayerOccupationAttributeProvider.PLAYER_OCCUPATION_ATTRIBUTE_PROVIDER).ifPresent(attributes -> {
            if (attributes.getOccupationId() != null && !attributes.getOccupationId().isBlank()) return;
            applyConfiguredOccupation(player, configured, attributes, true, true);
            InitItemConfig.grantToPlayer(player, occupationId);
            ItemPunishmentTool.refreshPenalties(player, attributes);
        });
    }

    public static void restoreConfiguredOccupation(ServerPlayer player, PlayerOccupationAttribute attributes) {
        Occupation occupation = OccupationConfig.getOccupation(attributes.getOccupationId());
        if (occupation != null) applyConfiguredOccupation(player, occupation, attributes, false, true);
    }

    public static void refreshConfiguredOccupation(ServerPlayer player, PlayerOccupationAttribute attributes) {
        Occupation occupation = OccupationConfig.getOccupation(attributes.getOccupationId());
        if (occupation != null) applyConfiguredOccupation(player, occupation, attributes, false, false);
    }

    private static void applyConfiguredOccupation(ServerPlayer player, Occupation occupation,
                                                  PlayerOccupationAttribute attributes, boolean resetLevels, boolean recoverHealth) {
        clearOccupationModifiers(player, attributes);
        player.getAttribute(LHWeaponStrengthenAttributes.BURDEN).setBaseValue(LHMiracleRoadConfig.COMMON.INIT_BURDEN.get());

        Map<String, Integer> levels = resetLevels ? new HashMap<>() : new HashMap<>(attributes.getOccupationAttributeLevel());
        if (occupation.getOccupationAttributes() != null) {
            for (OccupationAttribute type : occupation.getOccupationAttributes()) {
                String id = type.getType_id();
                if (id == null || id.isBlank()) continue;
                levels.computeIfAbsent(id, key -> type.getInit_lv());
            }
        }
        attributes.setCurioAttributeLevel(CurioEquipmentTool.equippedLevels(player, occupation));
        if (occupation.getOccupationAttributes() != null) {
            for (OccupationAttribute type : occupation.getOccupationAttributes()) {
                String id = type.getType_id();
                if (id == null || id.isBlank()) continue;
                applyConfiguredRewards(player, attributes, type, levels.get(id), recoverHealth);
            }
        }

        attributes.setOccupationId(occupation.getId());
        attributes.setOccupationAttributeLevel(levels);
        if (resetLevels) {
            int total = levels.values().stream().mapToInt(Integer::intValue).sum();
            attributes.setOccupationLevel(total - levels.size() * LHMiracleRoadConfig.COMMON.LEVEL_BASE.get() + 1);
            attributes.setInitialOccupationLevel(attributes.getOccupationLevel());
        } else if (attributes.getInitialOccupationLevel() == null) {
            // 旧存档没有记录起点，按该职业的初始属性推算一次。
            int initial = 1;
            if (occupation.getOccupationAttributes() != null) {
                for (OccupationAttribute type : occupation.getOccupationAttributes()) {
                    initial += type.getInit_lv() - LHMiracleRoadConfig.COMMON.LEVEL_BASE.get();
                }
            }
            attributes.setInitialOccupationLevel(Math.min(initial, attributes.getOccupationLevel()));
        }
        applyLevelRewards(player, occupation, attributes, recoverHealth);
        if (!recoverHealth && player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
        attributes.setEmpiricalCalculationFormula(LHMiracleRoadConfig.COMMON.EMPIRICAL_CALCULATION_FORMULA.get());
        if (attributes.getAttributeMaxLevel() < 1) {
            attributes.setAttributeMaxLevel(LHMiracleRoadConfig.COMMON.ATTRIBUTE_MAX_LEVEL.get());
        }
        attributes.setMaxLevel(LHMiracleRoadConfig.COMMON.MAX_LEVEL.get());
    }

    private static OccupationAttribute configuredAttribute(Occupation occupation, String typeId) {
        if (occupation.getOccupationAttributes() == null) return null;
        for (OccupationAttribute type : occupation.getOccupationAttributes()) {
            if (typeId.equals(type.getType_id())) return type;
        }
        return null;
    }

    public static Attribute pointsRewardAttribute(PointsReward reward) {
        String attributeId = reward.getAttribute_id();
        if (attributeId == null || attributeId.isBlank()) return null;
        String namespace = reward.getMod_id();
        if (namespace == null || namespace.isBlank()) namespace = "minecraft";
        String name = attributeId.contains(":") ? attributeId : namespace + ":" + attributeId;
        ResourceLocation id = ResourceLocation.tryParse(LHMiracleRoadTool.attributeId(name));
        if (id == null) return null;
        Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(id);
        if (attribute == null && id.getNamespace().equals("minecraft") && !id.getPath().contains(".")) {
            attribute = ForgeRegistries.ATTRIBUTES.getValue(new ResourceLocation("minecraft", "generic." + id.getPath()));
        }
        return attribute;
    }

    private static void applyConfiguredRewards(ServerPlayer player, PlayerOccupationAttribute attributes,
                                               OccupationAttribute type, int level, boolean recoverHealth) {
        int effectiveLevel = level + attributes.getCurioAttributeLevelValue(type.getType_id());
        for (PointsReward reward : type.getPointsRewards()) {
            AttributeModifier.Operation operation = LHMiracleRoadTool.stringConversionOperation(reward.getOperation());
            if (operation == null) continue;
            Attribute attribute = pointsRewardAttribute(reward);
            if (attribute == null) continue;
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance == null) continue;

            String key = ForgeRegistries.ATTRIBUTES.getKey(attribute) + "#" + type.getType_id();
            double amount = LHMiracleRoadTool.calculateTotalIncrease(effectiveLevel, reward.getValue(),
                    reward.getLv_promote_value(), reward.getLv_promote(), reward.getMin());
            AttributeModifier oldModifier = attributes.getAttributeModifier().remove(key);
            if (oldModifier != null) instance.removeModifier(oldModifier);
            if (amount != 0) {
                AttributeModifier modifier = new AttributeModifier(UUID.randomUUID(), "", amount, operation);
                instance.addTransientModifier(modifier);
                attributes.addAttributeModifier(key, modifier);
            }
            if (recoverHealth && attribute == Attributes.MAX_HEALTH) player.setHealth(player.getMaxHealth());
        }
    }

    private static void applyLevelRewards(ServerPlayer player, Occupation occupation,
                                          PlayerOccupationAttribute data, boolean recoverHealth) {
        int initial = data.getInitialOccupationLevel() == null ? data.getOccupationLevel() : data.getInitialOccupationLevel();
        int index = 0;
        for (OccupationConfig.LevelReward reward : occupation.allLevelRewards()) {
            int row = index++;
            if (reward == null || reward.attribute_id() == null) continue;
            Attribute attribute = LHMiracleRoadTool.stringConversionAttribute(reward.attribute_id());
            AttributeModifier.Operation operation = LHMiracleRoadTool.stringConversionOperation(reward.operation());
            if (attribute == null || operation == null) continue;
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance == null) continue;
            double amount = reward.value() * reward.count(initial, data.getOccupationLevel());
            if (!Double.isFinite(amount)) continue;
            // 同一属性可以在多个等级重复出现，独立于普通加点奖励。
            String key = ForgeRegistries.ATTRIBUTES.getKey(attribute) + "#level:" + row;
            AttributeModifier old = data.getAttributeModifier().get(key);
            if (old != null && old.getAmount() == amount && old.getOperation() == operation) continue;
            if (old != null) {
                instance.removeModifier(old);
                data.getAttributeModifier().remove(key);
            }
            if (amount == 0) continue;
            AttributeModifier modifier = new AttributeModifier(UUID.randomUUID(), "Occupation level reward", amount, operation);
            instance.addTransientModifier(modifier);
            data.addAttributeModifier(key, modifier);
            if (recoverHealth && attribute == Attributes.MAX_HEALTH) player.setHealth(player.getMaxHealth());
        }
    }

    private static void clearOccupationModifiers(ServerPlayer player, PlayerOccupationAttribute attributes) {
        attributes.getAttributeModifier().forEach((key, modifier) -> {
            Attribute attribute = LHMiracleRoadTool.stringConversionAttribute(key);
            AttributeInstance instance = attribute == null ? null : player.getAttribute(attribute);
            if (instance != null) instance.removeModifier(modifier);
        });
        attributes.clearAttributeModifier();
    }

    public static void refreshAttributeRewards(ServerPlayer player, PlayerOccupationAttribute attributes,
                                               String typeId, int level) {
        Occupation occupation = OccupationConfig.getOccupation(attributes.getOccupationId());
        if (occupation == null) return;
        OccupationAttribute type = configuredAttribute(occupation, typeId);
        if (type != null) {
            applyConfiguredRewards(player, attributes, type, level, false);
            if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
        }
    }

    // 单次请求限制公式求值次数，避免异常数据包占用服务端主线程。
    public static final int MAX_BATCH = 4096;

    public static boolean applyUpgrades(ServerPlayer player, PlayerOccupationAttribute data, String occupationId,
                                        int baseLevel, Map<String, Integer> changes) {
        if (!occupationId.equals(data.getOccupationId()) || data.getOccupationLevel() != baseLevel
                || changes.isEmpty() || changes.size() > MAX_BATCH) return false;
        Occupation occupation = OccupationConfig.getOccupation(occupationId);
        if (occupation == null || occupation.getOccupationAttributes() == null) return false;

        // 先验证全部属性和总消耗，避免某一项超限时已经扣掉其他项的费用。
        Map<String, OccupationAttribute> types = new HashMap<>();
        for (OccupationAttribute type : occupation.getOccupationAttributes()) {
            if (type != null) types.putIfAbsent(type.getType_id(), type);
        }
        int total = 0;
        for (var entry : changes.entrySet()) {
            int count = entry.getValue();
            OccupationAttribute type = types.get(entry.getKey());
            Integer level = data.getOccupationAttributeLevel().get(entry.getKey());
            if (count <= 0 || count > MAX_BATCH - total || type == null || level == null
                    || !isWithinAttributeLimit(data, level, type.getMax_lv(), count)) return false;
            total += count;
        }
        UpgradePayment payment = quoteUpgrade(data, total, LHMiracleRoadConfig.COMMON.EMPIRICAL_CALCULATION_FORMULA.get());
        if (payment == null) return false;

        changes.forEach((id, count) -> {
            int level = data.getOccupationAttributeLevel().get(id) + count;
            applyConfiguredRewards(player, data, types.get(id), level, true);
            data.putOccupationAttributeLevel(id, level);
        });
        data.setPoints(payment.remainingPoints());
        data.setOccupationExperience(payment.remainingSouls());
        data.setOccupationLevel(baseLevel + total);
        applyLevelRewards(player, occupation, data, true);
        ItemPunishmentTool.refreshPenalties(player, data);
        return true;
    }

    public static boolean isWithinAttributeLimit(PlayerOccupationAttribute attributes, int level, int configuredLimit, int count) {
        return (long) level + count <= attributeLevelLimit(attributes, configuredLimit);
    }

    public static int attributeLevelLimit(PlayerOccupationAttribute attributes, int configuredLimit) {
        int override = attributes.getAttributeMaxLevel();
        return override > 0 ? override : configuredLimit;
    }

    public static boolean canPayForUpgrade(PlayerOccupationAttribute attributes, int count) {
        return quoteUpgrade(attributes, count, attributes.getEmpiricalCalculationFormula()) != null;
    }

    public static UpgradePayment quoteUpgrade(PlayerOccupationAttribute attributes, int count, String formula) {
        int level = attributes.getOccupationLevel();
        if (count < 0 || count > MAX_BATCH || (long) level + count > attributes.getMaxLevel()) return null;

        // 先计算每一级的消耗，再统一扣除，避免一次升十级时只完成部分升级。
        int points = attributes.getPoints();
        long souls = attributes.getOccupationExperience();
        for (int i = 0; i < count; i++) {
            if (points > 0) {
                points--;
            } else {
                if (formula == null || formula.isBlank()) return null;
                int cost = Math.max(0, LHMiracleRoadTool.evaluateUpgradeSoulCost(formula, level + i));
                if (souls < cost) return null;
                souls -= cost;
            }
        }
        return new UpgradePayment(points, souls);
    }

    public record UpgradePayment(int remainingPoints, long remainingSouls) {
    }

    public static void resetLevel(ServerPlayer player, PlayerOccupationAttribute attributes) {
        Occupation configured = OccupationConfig.getOccupation(attributes.getOccupationId());
        if (configured == null) return;
        applyConfiguredOccupation(player, configured, attributes, true, true);
        ItemPunishmentTool.refreshPenalties(player, attributes);
    }

    public static void resetLevelReturnPoints(ServerPlayer player, PlayerOccupationAttribute attributes) {
        if (OccupationConfig.getOccupation(attributes.getOccupationId()) == null) return;
        Map<String, Integer> previousLevels = attributes.getOccupationAttributeLevel();
        resetLevel(player, attributes);
        int points = 0;
        for (Map.Entry<String, Integer> entry : attributes.getOccupationAttributeLevel().entrySet()) {
            int initial = entry.getValue();
            points += Math.max(0, previousLevels.getOrDefault(entry.getKey(), initial) - initial);
        }
        attributes.addPoints(points);
    }

    public static void resetOccupation(ServerPlayer player,PlayerOccupationAttribute playerOccupationAttribute){
        playerOccupationAttribute.setOccupationId(null);
        clearOccupationModifiers(player, playerOccupationAttribute);
        SyncTool.synchronizationClient(playerOccupationAttribute,player);
        //更新玩家奖惩状态
        ItemPunishmentTool.refreshPenalties(player,playerOccupationAttribute);
    }
}
