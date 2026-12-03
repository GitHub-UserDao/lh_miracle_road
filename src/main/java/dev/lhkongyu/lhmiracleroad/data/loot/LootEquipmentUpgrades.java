package dev.lhkongyu.lhmiracleroad.data.loot;

import dev.lhkongyu.lhmiracleroad.config.LHMiracleRoadConfig;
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

public final class LootEquipmentUpgrades {
    private static final double WEAPON_STRENGTHEN_CHANCE = 0.12;
    private static final double EQUIPMENT_STRENGTHEN_CHANCE = 0.08;
    private static final double INFUSION_CHANCE = 0.05;
    private static final int MAX_LOOT_LEVEL = 9;

    private LootEquipmentUpgrades() {}

    public static ItemStack apply(ItemStack stack, RandomSource random, float luck) {
        if (stack.isEmpty() || !LHMiracleRoadConfig.COMMON.ENABLE_LOOT_EQUIPMENT_UPGRADES.get()
                || !LHMiracleRoadTool.itemIsWeaponsAndEquipmentAll(stack)) return stack;

        boolean weapon = LHMiracleRoadTool.itemIsWeaponsAll(stack);
        var gemTag = stack.getTagElement("lh_gem");
        boolean strengthen = (gemTag == null || gemTag.getInt("strengthen_lv") <= 0)
                && random.nextDouble() < chance(weapon ? WEAPON_STRENGTHEN_CHANCE : EQUIPMENT_STRENGTHEN_CHANCE, luck);
        boolean infuse = weapon && GemTool.getInfusion(stack).isEmpty()
                && random.nextDouble() < chance(INFUSION_CHANCE, luck);

        ItemStack result = strengthen ? StrengthenGem.strengthenTo(stack, rollLevel(random)) : stack;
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

    static double chance(double base, float luck) {
        float finiteLuck = Float.isFinite(luck) ? luck : 0.0F;
        return Mth.clamp(base + LHMiracleRoadTool.getLuckBonus(2 * base, finiteLuck), 0.0, 1.0);
    }

    static int rollLevel(RandomSource random) {
        int roll = random.nextInt(MAX_LOOT_LEVEL * (MAX_LOOT_LEVEL + 1) / 2);
        int level = 1;
        for (int weight = MAX_LOOT_LEVEL; roll >= weight; weight--) {
            roll -= weight;
            level++;
        }
        return level;
    }
}
