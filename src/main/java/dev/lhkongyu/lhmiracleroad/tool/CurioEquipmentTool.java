package dev.lhkongyu.lhmiracleroad.tool;

import dev.lhkongyu.lhmiracleroad.capability.PlayerOccupationAttribute;
import dev.lhkongyu.lhmiracleroad.config.curio.CurioConfig.Stat;
import dev.lhkongyu.lhmiracleroad.config.occupation.Occupation;
import dev.lhkongyu.lhmiracleroad.config.occupation.OccupationConfig;
import dev.lhkongyu.lhmiracleroad.data.loot.nbt.CreedTalismanData;
import dev.lhkongyu.lhmiracleroad.data.loot.nbt.MiraculousTalismanData;
import dev.lhkongyu.lhmiracleroad.items.curio.CreedTalismanItem;
import dev.lhkongyu.lhmiracleroad.items.curio.LHMiracleRoadCurioItem;
import dev.lhkongyu.lhmiracleroad.items.curio.MiraculousTalismanItem;
import dev.lhkongyu.lhmiracleroad.items.curio.talisman.BigShieldTalisman;
import net.minecraft.server.level.ServerPlayer;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class CurioEquipmentTool {
    private CurioEquipmentTool() {}

    // 合并装备与饰品的临时加成，沿用原有加成同步字段。
    public static Map<String, Integer> equippedLevels(ServerPlayer player, Occupation job) {
        Map<String, Integer> levels = new HashMap<>();
        if (job == null || job.getOccupationAttributes() == null) return levels;
        Set<String> occupationTypes = new HashSet<>();
        for (var type : job.getOccupationAttributes()) occupationTypes.add(type.getType_id());
        EquipmentLevelBonus.collect(player, occupationTypes, levels);
        CuriosApi.getCuriosInventory(player).ifPresent(inventory -> {
            var slots = inventory.findCurios(stack -> stack.getItem() instanceof CreedTalismanItem
                    || stack.getItem() instanceof MiraculousTalismanItem);
            for (var slot : slots) {
                var stack = slot.stack();
                if (stack.getItem() instanceof CreedTalismanItem) {
                    addLevel(levels, occupationTypes, CreedTalismanData.getCreedTalismanData(stack),
                            Stat.CREED_TALISMAN_LEVEL.integer(false));
                } else {
                    var attributes = MiraculousTalismanData.getMiraculousTalismanData(stack);
                    if (attributes == null) continue;
                    int level = Stat.MIRACULOUS_TALISMAN_LEVEL.integer(false);
                    for (var attribute : attributes) {
                        if (attribute.isJsonPrimitive() && attribute.getAsJsonPrimitive().isString()) {
                            addLevel(levels, occupationTypes, attribute.getAsString(), level);
                        }
                    }
                }
            }
        });
        return levels;
    }

    private static void addLevel(Map<String, Integer> levels, Set<String> occupationTypes, String type, int amount) {
        if (type != null && amount > 0 && occupationTypes.contains(type)) levels.merge(type, amount, Integer::sum);
    }

    public static boolean refreshLevels(ServerPlayer player, PlayerOccupationAttribute data) {
        var levels = data.getOccupationAttributeLevel();
        var previous = data.getCurioAttributeLevel();
        var current = equippedLevels(player, OccupationConfig.getOccupation(data.getOccupationId()));
        if (previous.equals(current)) return false;

        data.setCurioAttributeLevel(current);
        var affected = new HashSet<>(previous.keySet());
        affected.addAll(current.keySet());
        for (String type : affected) {
            if (levels.containsKey(type) && !previous.getOrDefault(type, 0).equals(current.getOrDefault(type, 0))) {
                PlayerAttributeTool.refreshAttributeRewards(player, data, type, levels.get(type));
            }
        }
        return true;
    }

    public static void refreshModifiers(ServerPlayer player) {
        CuriosApi.getCuriosInventory(player).ifPresent(inventory -> {
            for (var slot : inventory.findCurios(stack -> stack.getItem() instanceof LHMiracleRoadCurioItem)) {
                var stack = slot.stack();
                var curio = (LHMiracleRoadCurioItem) stack.getItem();
                if (curio instanceof BigShieldTalisman) continue;
                var context = slot.slotContext();
                var id = CuriosApi.getSlotUuid(context);
                var attributes = curio.getAttributeModifiers(context, id, stack).keySet();
                if (attributes.isEmpty()) continue;
                var effective = CuriosApi.getAttributeModifiers(context, id, stack);
                for (var attribute : attributes) {
                    var instance = player.getAttribute(attribute);
                    if (instance == null) continue;
                    var current = instance.getModifier(id);
                    if (current == null) continue;
                    for (var modifier : effective.get(attribute)) {
                        if (!id.equals(modifier.getId())) continue;
                        if (current.getAmount() != modifier.getAmount() || current.getOperation() != modifier.getOperation()) {
                            instance.removeModifier(current);
                            instance.addTransientModifier(modifier);
                        }
                        break;
                    }
                }
            }
        });
        BigShieldTalisman.refreshModifier(player);
    }
}
