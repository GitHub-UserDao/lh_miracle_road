package dev.lhkongyu.lhmiracleroad.tool;

import dev.lhkongyu.lhmiracleroad.config.occupation.Occupation;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.Set;

public final class EquipmentLevelBonus {
    public static final String TAG = "lh_occupation_bonus";

    private EquipmentLevelBonus() {}

    public static int amount(ItemStack stack, String type) {
        var tag = stack.getTagElement(TAG);
        return tag == null ? 0 : Math.max(0, Math.min(10000, tag.getInt(type)));
    }

    public static boolean validSlot(ItemStack stack, EquipmentSlot slot) {
        if (slot.getType() == EquipmentSlot.Type.ARMOR) return LivingEntity.getEquipmentSlotForItem(stack) == slot;
        return !LHMiracleRoadTool.itemIsArmors(stack);
    }

    public static void collect(Player player, Set<String> types, Map<String, Integer> levels) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = player.getItemBySlot(slot);
            var tag = stack.getTagElement(TAG);
            if (stack.isEmpty() || tag == null || !validSlot(stack, slot)) continue;
            for (String type : tag.getAllKeys()) {
                int value = amount(stack, type);
                if (value > 0 && types.contains(type)) levels.merge(type, value, Integer::sum);
            }
        }
    }

    public static void tooltip(ItemStack stack, Occupation job, List<Component> lines) {
        if (job == null || job.getOccupationAttributes() == null) return;
        for (var type : job.getOccupationAttributes()) {
            int value = amount(stack, type.getType_id());
            if (value > 0) lines.add(Component.literal("+" + value + " ").append(type.displayName()).withStyle(ChatFormatting.AQUA));
        }
    }
}
