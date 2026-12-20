package dev.lhkongyu.lhmiracleroad.data.loot;

import dev.lhkongyu.lhmiracleroad.config.LHMiracleRoadConfig;
import dev.lhkongyu.lhmiracleroad.config.occupation.OccupationConfig;
import dev.lhkongyu.lhmiracleroad.tool.EquipmentLevelBonus;
import dev.lhkongyu.lhmiracleroad.items.gem.AttributeGem;
import dev.lhkongyu.lhmiracleroad.items.gem.StrengthenGem;
import dev.lhkongyu.lhmiracleroad.registry.TagsRegistry;
import dev.lhkongyu.lhmiracleroad.tool.GemTool;
import dev.lhkongyu.lhmiracleroad.tool.LHMiracleRoadTool;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;

public final class LootEquipmentUpgrades {

    private LootEquipmentUpgrades() {}

    public static ItemStack apply(ItemStack stack, RandomSource random, float luck) {
        if (stack.isEmpty() || !LHMiracleRoadConfig.COMMON.ENABLE_LOOT_EQUIPMENT_UPGRADES.get()
                || !LHMiracleRoadTool.itemIsWeaponsAndEquipmentAll(stack)) return stack;

        var config = LHMiracleRoadConfig.COMMON;
        boolean weapon = LHMiracleRoadTool.itemIsWeaponsAll(stack);
        double strengthenChance = config.ENABLE_LOOT_STRENGTHEN.get()
                ? chance(weapon ? config.LOOT_WEAPON_STRENGTHEN_CHANCE.get()
                        : config.LOOT_EQUIPMENT_STRENGTHEN_CHANCE.get(), luck) : 0.0;
        double infusionChance = weapon && config.ENABLE_LOOT_INFUSION.get()
                ? chance(config.LOOT_INFUSION_CHANCE.get(), luck) : 0.0;
        ItemStack result = rollUpgrades(stack, random, strengthenChance, infusionChance,
                config.LOOT_STRENGTHEN_MIN.get(), config.LOOT_STRENGTHEN_MAX.get());
        if (config.ENABLE_LOOT_OCCUPATION_BONUS.get() && result.getTagElement(EquipmentLevelBonus.TAG) == null
                && random.nextDouble() < chance(config.LOOT_OCCUPATION_BONUS_CHANCE.get(), luck)) {
            return rollOccupationBonus(result, random, luck);
        }
        return result;
    }

    public static ItemStack rollSpawnWeapon(ItemStack stack, RandomSource random) {
        // 出生武器独立判定，不受战利品开关、幸运值和职业词条影响。
        var config = LHMiracleRoadConfig.COMMON;
        return rollUpgrades(stack, random,
                config.ENABLE_MOB_WEAPON_STRENGTHEN.get() ? config.MOB_WEAPON_STRENGTHEN_CHANCE.get() : 0.0,
                config.ENABLE_MOB_WEAPON_INFUSION.get() ? config.MOB_WEAPON_INFUSION_CHANCE.get() : 0.0,
                config.MOB_STRENGTHEN_MIN.get(), config.MOB_STRENGTHEN_MAX.get());
    }

    private static ItemStack rollUpgrades(ItemStack stack, RandomSource random, double strengthenChance,
                                          double infusionChance, int minLevel, int maxLevel) {
        var gemTag = stack.getTagElement("lh_gem");
        boolean strengthen = strengthenChance > 0 && (gemTag == null || gemTag.getInt("strengthen_lv") <= 0)
                && random.nextDouble() < strengthenChance;
        boolean infuse = infusionChance > 0 && LHMiracleRoadTool.canInfuseWeapon(stack) && GemTool.getInfusion(stack).isEmpty()
                && random.nextDouble() < infusionChance;

        ItemStack result = strengthen ? StrengthenGem.strengthenTo(stack, rollLevel(random, minLevel, maxLevel)) : stack;
        if (infuse) {
            var gems = BuiltInRegistries.ITEM.getTag(TagsRegistry.GEM).stream()
                    .flatMap(group -> group.stream()).map(Holder::value).map(Item::getDefaultInstance)
                    .filter(gem -> GemTool.getGemType(gem) != null).toList();
            if (!gems.isEmpty()) {
                ItemStack infused = AttributeGem.attributeStrengthen(result, gems.get(random.nextInt(gems.size())));
                if (!infused.isEmpty()) result = infused;
            }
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
