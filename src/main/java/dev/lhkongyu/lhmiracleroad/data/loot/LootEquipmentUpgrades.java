package dev.lhkongyu.lhmiracleroad.data.loot;

import dev.lhkongyu.lhmiracleroad.config.LHMiracleRoadConfig;
import dev.lhkongyu.lhmiracleroad.config.occupation.OccupationConfig;
import dev.lhkongyu.lhmiracleroad.tool.EquipmentLevelBonus;
import dev.lhkongyu.lhmiracleroad.tool.LHMiracleRoadTool;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;

public final class LootEquipmentUpgrades {

    private LootEquipmentUpgrades() {}

    public static ItemStack apply(ItemStack result, RandomSource random, float luck) {
        var config = LHMiracleRoadConfig.COMMON;
        if (config.ENABLE_LOOT_OCCUPATION_BONUS.get() && result.getTagElement(EquipmentLevelBonus.TAG) == null
                && random.nextDouble() < chance(config.LOOT_OCCUPATION_BONUS_CHANCE.get(), luck)) {
            return rollOccupationBonus(result, random, luck);
        }
        return result;
    }
    public static ItemStack rollOccupationBonus(ItemStack result, RandomSource random, float luck) {
        var config = LHMiracleRoadConfig.COMMON;
        var pool = new ArrayList<>(OccupationConfig.getAttributeTypeIds());
        if (pool.isEmpty()) return result;
        result = result.copy();
        var bonus = result.getOrCreateTagElement(EquipmentLevelBonus.TAG);
        int count = Math.min(pool.size(), config.LOOT_OCCUPATION_BONUS_COUNT.get());
        int low = Math.min(config.LOOT_OCCUPATION_BONUS_MIN.get(), config.LOOT_OCCUPATION_BONUS_MAX.get());
        int high = Math.max(config.LOOT_OCCUPATION_BONUS_MIN.get(), config.LOOT_OCCUPATION_BONUS_MAX.get());
        double luckBonus = Float.isFinite(luck) ? LHMiracleRoadTool.getLuckBonus(1, Math.max(0, luck)) : 0;
        for (int i = 0; i < count; i++) {
            String type = pool.remove(random.nextInt(pool.size()));
            // 幸运越高，越有机会从递减权重切换为均匀抽取。
            int level = random.nextDouble() < luckBonus ? low + random.nextInt(high - low + 1)
                    : rollLevel(random, low, high);
            bonus.putInt(type, level);
        }
        return result;
    }

    static double chance(double base, float luck) {
        float finiteLuck = Float.isFinite(luck) ? luck : 0.0F;
        return Mth.clamp(base + LHMiracleRoadTool.getLuckBonus(2 * base, finiteLuck), 0.0, 1.0);
    }

    static int rollLevel(RandomSource random, int first, int second) {
        int size = Math.abs(first - second) + 1;
        int roll = random.nextInt(size * (size + 1) / 2);
        int level = Math.min(first, second);
        for (int weight = size; roll >= weight; weight--) {
            roll -= weight;
            level++;
        }
        return level;
    }
}
