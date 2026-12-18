package dev.lhkongyu.lhmiracleroad.event;

import com.google.common.collect.Lists;
import dev.lhkongyu.lhmiracleroad.LHMiracleRoad;
import dev.lhkongyu.lhmiracleroad.config.LHMiracleRoadConfig;
import dev.lhkongyu.lhmiracleroad.data.loot.function.CurioFunction;
import dev.lhkongyu.lhmiracleroad.registry.ItemsRegistry;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

@Mod.EventBusSubscriber(modid = LHMiracleRoad.MODID)
public class LootEvent {

    private static final String lootEntityPrefix = "entities/";

    @SubscribeEvent
    public static void modifyVanillaLootPools(final LootTableLoadEvent event) {

        //配置实体战利品掉落
        entityLoot(event);

        // 优先依据战利品表类型识别，兼容未声明类型的常规宝箱路径。
        var params = event.getTable().getParamSet();
        String path = "/" + event.getName().getPath() + "/";
        if (params == LootContextParamSets.CHEST || (params == LootContextParamSets.ALL_PARAMS
                && (path.contains("/chests/") || path.contains("/chest/")))) {
            commonLootTable(event);
            commonCuriosLoot(event);
            meteoricIronLoot(event);
        }

        //堡垒系列
        if (event.getName().equals(BuiltInLootTables.BASTION_OTHER) || event.getName().equals(BuiltInLootTables.BASTION_BRIDGE)
                || event.getName().equals(BuiltInLootTables.BASTION_HOGLIN_STABLE) || event.getName().equals(BuiltInLootTables.BASTION_TREASURE)) {
            //贪婪银蛇戒指
            event.getTable().addPool(LootPool.lootPool()
                    .when(LootItemRandomChanceCondition.randomChance(0.03f))
                    .add(LootItem.lootTableItem(ItemsRegistry.GREEDY_SILVER_SERPENT_RING.get()))
                    .build());

            event.getTable().addPool(LootPool.lootPool()
                    .when(LootItemRandomChanceCondition.randomChance(0.003f))
                    .add(LootItem.lootTableItem(ItemsRegistry.METEORIC_IRON_BLOCK.get()))
                    .apply(CurioFunction.builder())
                    .build());
        }

        //丛林神庙
        if (event.getName().equals(BuiltInLootTables.JUNGLE_TEMPLE) || event.getName().equals(BuiltInLootTables.JUNGLE_TEMPLE_DISPENSER)) {

            event.getTable().addPool(LootPool.lootPool()
                    .when(LootItemRandomChanceCondition.randomChance(0.05f))
                    .add(LootItem.lootTableItem(ItemsRegistry.HUNTERS_MARK.get()))
                    .build());
        }

        //古城
        if (event.getName().equals(BuiltInLootTables.ANCIENT_CITY)) {

            superlativeCurrencyLootTable(event);

            //古老咒术戒指
            event.getTable().addPool(LootPool.lootPool()
                    .when(LootItemRandomChanceCondition.randomChance(0.03f))
                    .add(LootItem.lootTableItem(ItemsRegistry.ANCIENT_SPELLCRAFT_RING.get()))
                    .build());

            //远古核心
            event.getTable().addPool(LootPool.lootPool()
                    .when(LootItemRandomChanceCondition.randomChance(0.015f))
                    .add(LootItem.lootTableItem(ItemsRegistry.ANCIENT_CORE.get()))
                    .build());
        }

        //末地城
        if (event.getName().equals(BuiltInLootTables.END_CITY_TREASURE)) {
            superlativeCurrencyLootTable(event);
        }

    }

    private static void commonLootTable(final LootTableLoadEvent event){
        var config = LHMiracleRoadConfig.COMMON;
        // 灵魂道具
        event.getTable().addPool(LootPool.lootPool()
                .when(LootItemRandomChanceCondition.randomChance(config.COMMON_SOUL_CHANCE.get().floatValue()))
                .setRolls(UniformGenerator.between(1, 3))
                .add(LootItem.lootTableItem(ItemsRegistry.LARGE_BLOCK_SOUL.get()).setWeight(12))
                .add(LootItem.lootTableItem(ItemsRegistry.STRAY_LARGE_BLOCK_SOUL.get()).setWeight(8))
                .add(LootItem.lootTableItem(ItemsRegistry.ADVENTURER_LARGE_BLOCK_SOUL.get()).setWeight(4))
                .add(LootItem.lootTableItem(ItemsRegistry.UNKNOWN_SOLDIER_SOUL.get()).setWeight(3))
                .add(LootItem.lootTableItem(ItemsRegistry.UNKNOWN_SOLDIER_LARGE_BLOCK_SOUL.get()).setWeight(2))
                .add(LootItem.lootTableItem(ItemsRegistry.EXHAUSTED_KNIGHT_SOUL.get()).setWeight(1))
                .build());

        //战利品袋道具
        event.getTable().addPool(LootPool.lootPool()
                .when(LootItemRandomChanceCondition.randomChance(config.COMMON_TROPHY_CHANCE.get().floatValue()))
                .setRolls(UniformGenerator.between(1, 3))
                .add(LootItem.lootTableItem(ItemsRegistry.COMMON_TROPHY.get()).setWeight(45))
                .add(LootItem.lootTableItem(ItemsRegistry.EXQUISITE_TROPHY.get()).setWeight(30))
                .add(LootItem.lootTableItem(ItemsRegistry.RARE_TROPHY.get()).setWeight(20))
                .add(LootItem.lootTableItem(ItemsRegistry.EPIC_TROPHY.get()).setWeight(config.EPIC_TROPHY_WEIGHT.get()))
                .add(LootItem.lootTableItem(ItemsRegistry.LEGEND_TROPHY.get()).setWeight(config.LEGEND_TROPHY_WEIGHT.get()))
                .build());

        //粉末道具
        float powderChance = LHMiracleRoadConfig.COMMON.COMMON_POWDER_CHANCE.get().floatValue();
        event.getTable().addPool(LootPool.lootPool()
                .when(LootItemRandomChanceCondition.randomChance(powderChance))
                .setRolls(UniformGenerator.between(1, 3))
                .add(LootItem.lootTableItem(ItemsRegistry.FLAME_DUST.get()).setWeight(10))
                .add(LootItem.lootTableItem(ItemsRegistry.LIGHTNING_DUST.get()).setWeight(10))
                .add(LootItem.lootTableItem(ItemsRegistry.DARK_DUST.get()).setWeight(10))
                .add(LootItem.lootTableItem(ItemsRegistry.BLOOD_DUST.get()).setWeight(10))
                .add(LootItem.lootTableItem(ItemsRegistry.ICE_DUST.get()).setWeight(10))
                .add(LootItem.lootTableItem(ItemsRegistry.POISON_DUST.get()).setWeight(10))
                .add(LootItem.lootTableItem(ItemsRegistry.HOLY_DUST.get()).setWeight(10))
                .add(LootItem.lootTableItem(ItemsRegistry.SOUL_DUST.get()).setWeight(10))
                .add(LootItem.lootTableItem(ItemsRegistry.SAKURA_DUST.get()).setWeight(10))
                .add(LootItem.lootTableItem(ItemsRegistry.REPAIR_LIGHT_DUST.get()).setWeight(10))
                .add(LootItem.lootTableItem(ItemsRegistry.BLACK_FLAME_DUST.get()).setWeight(5))
                .build());

        // 神秘符石独立判定，可以与宝石同时出现。
        event.getTable().addPool(LootPool.lootPool()
                .when(LootItemRandomChanceCondition.randomChance(config.COMMON_MYSTERIOUS_RUNESTONE_CHANCE.get().floatValue()))
                .setRolls(ConstantValue.exactly(1))
                .add(LootItem.lootTableItem(ItemsRegistry.MYSTERIOUS_RUNESTONE.get()))
                .apply(CurioFunction.builder())
                .build());

        // 整个宝石池只判定一次，命中后等权抽取一颗。
        var gemPool = LootPool.lootPool()
                .when(LootItemRandomChanceCondition.randomChance(config.COMMON_GEM_CHANCE.get().floatValue()))
                .setRolls(ConstantValue.exactly(1));
        for (var gem : List.of(
                ItemsRegistry.FLAME_GEM, ItemsRegistry.LIGHTNING_GEM, ItemsRegistry.DARK_GEM,
                ItemsRegistry.BLOOD_GEM, ItemsRegistry.ICE_GEM, ItemsRegistry.HOLY_GEM,
                ItemsRegistry.SOUL_GEM, ItemsRegistry.HEAVY_GEM, ItemsRegistry.POISON_GEM,
                ItemsRegistry.SHARP_GEM)) {
            gemPool.add(LootItem.lootTableItem(gem.get()).setWeight(1));
        }
        event.getTable().addPool(gemPool.build());
    }

    private static void commonCuriosLoot(final LootTableLoadEvent event) {
        float curioChance = LHMiracleRoadConfig.COMMON.COMMON_CURIO_CHANCE.get().floatValue();
        event.getTable().addPool(LootPool.lootPool()
                .when(LootItemRandomChanceCondition.randomChance(curioChance))
                .setRolls(UniformGenerator.between(1, 1))
                .add(LootItem.lootTableItem(ItemsRegistry.LIFE_RING.get()).setWeight(10))
                .add(LootItem.lootTableItem(ItemsRegistry.RECOVERY_RING.get()).setWeight(10))
                .add(LootItem.lootTableItem(ItemsRegistry.CAT_RING.get()).setWeight(10))
                .add(LootItem.lootTableItem(ItemsRegistry.BERSERK_BRACELET.get()).setWeight(10))
                .add(LootItem.lootTableItem(ItemsRegistry.HEAVY_BRACELET.get()).setWeight(10))
                .add(LootItem.lootTableItem(ItemsRegistry.LUCKY_BRACELET.get()).setWeight(10))
                .add(LootItem.lootTableItem(ItemsRegistry.CREED_TALISMAN.get()).setWeight(5))
                .add(LootItem.lootTableItem(ItemsRegistry.WARRIOR_TALISMAN.get()).setWeight(10))
                .add(LootItem.lootTableItem(ItemsRegistry.ABYSSBIND_BRACELET.get()).setWeight(10))
                .apply(CurioFunction.builder())
                .build());
    }

    private static void meteoricIronLoot(final LootTableLoadEvent event) {
        float fragmentChance = LHMiracleRoadConfig.COMMON.METEORIC_FRAGMENT_CHANCE.get().floatValue();
        addItemDrops(event, fragmentChance, List.of(ItemsRegistry.METEORIC_IRON_FRAGMENT));
        addItemDrops(event, fragmentChance / 2, List.of(ItemsRegistry.METEORIC_IRON_BIG_FRAGMENT));
    }

    private static void addItemDrops(LootTableLoadEvent event, float chance, List<RegistryObject<Item>> items) {
        for (RegistryObject<Item> item : items) {
            event.getTable().addPool(LootPool.lootPool()
                    .when(LootItemRandomChanceCondition.randomChance(chance))
                    .add(LootItem.lootTableItem(item.get()))
                    .build());
        }
    }

    private static void superlativeCurrencyLootTable(final  LootTableLoadEvent event){
        event.getTable().addPool(LootPool.lootPool()
                .when(LootItemRandomChanceCondition.randomChance(LHMiracleRoadConfig.COMMON.DEATH_SOUL_PROBABILITY.get().floatValue()))
                .add(LootItem.lootTableItem(ItemsRegistry.DEATH_SOUL.get()))
                .build());

        event.getTable().addPool(LootPool.lootPool()
                .when(LootItemRandomChanceCondition.randomChance(LHMiracleRoadConfig.COMMON.FORGET_WATER_PROBABILITY.get().floatValue()))
                .add(LootItem.lootTableItem(ItemsRegistry.FORGET_WATER.get()))
                .build());

        event.getTable().addPool(LootPool.lootPool()
                .when(LootItemRandomChanceCondition.randomChance(LHMiracleRoadConfig.COMMON.KING_SOUL_PROBABILITY.get().floatValue()))
                .add(LootItem.lootTableItem(ItemsRegistry.KING_SOUL.get()))
                .build());

        event.getTable().addPool(LootPool.lootPool()
                .when(LootItemRandomChanceCondition.randomChance(0.015f))
                .add(LootItem.lootTableItem(ItemsRegistry.MIRACULOUS_TALISMAN.get()))
                .apply(CurioFunction.builder())
                .build());

        event.getTable().addPool(LootPool.lootPool()
                .when(LootItemRandomChanceCondition.randomChance(0.03f))
                .add(LootItem.lootTableItem(ItemsRegistry.METEORIC_IRON_BLOCK.get()))
                .apply(CurioFunction.builder())
                .build());
    }

    private static void entityLoot(final  LootTableLoadEvent event){
        String name = event.getName().toString();
        if (!name.contains(lootEntityPrefix)) return;
        customEntityLoot(event,name);
        String entityName = name.substring(name.lastIndexOf(':') + 1);
        if (ordinaryMobLoot(event,entityName)) return;
        if (eliteMobLoot(event,entityName)) return;
        if (specialEliteMobLoot(event,entityName)) return;
        liegeMobLoot(event,entityName);
    }

    private static boolean ordinaryMobLoot(final  LootTableLoadEvent event,String entityName){
        List<? extends String> ordinaryMobConfig = LHMiracleRoadConfig.COMMON.ORDINARY_MOB.get();
        List<String> ordinaryMob = Lists.newArrayList();
        // 在数组中的每个元素前加上前缀
        for (String string : ordinaryMobConfig) {
            ordinaryMob.add(lootEntityPrefix + string);
        }

        if (ordinaryMob.contains(entityName)) {
            event.getTable().addPool(LootPool.lootPool()
                    .when(LootItemRandomChanceCondition.randomChance(LHMiracleRoadConfig.COMMON.ORDINARY_LOOT_SOON_ELAPSE_SOUL_ODDS.get().floatValue()))
                    .add(LootItem.lootTableItem(ItemsRegistry.SOON_ELAPSE_SOUL.get()))
                    .build());
            event.getTable().addPool(LootPool.lootPool()
                    .when(LootItemRandomChanceCondition.randomChance(LHMiracleRoadConfig.COMMON.ORDINARY_LOOT_INCOMPLETE_SOUL_ODDS.get().floatValue()))
                    .add(LootItem.lootTableItem(ItemsRegistry.INCOMPLETE_SOUL.get()))
                    .build());
            return true;
        }

        return false;
    }

    private static boolean eliteMobLoot(final  LootTableLoadEvent event,String entityName){
        List<? extends String> eliteMobConfig = LHMiracleRoadConfig.COMMON.ELITE_MOB.get();
        List<String> eliteMob = Lists.newArrayList();
        // 在数组中的每个元素前加上前缀
        for (String string : eliteMobConfig) {
            eliteMob.add(lootEntityPrefix + string);
        }

        if (eliteMob.contains(entityName)) {
            event.getTable().addPool(LootPool.lootPool()
                    .when(LootItemRandomChanceCondition.randomChance(LHMiracleRoadConfig.COMMON.ELITE_LOOT_SOUL_ODDS.get().floatValue()))
                    .add(LootItem.lootTableItem(ItemsRegistry.LARGE_BLOCK_SOUL.get()))
                    .build());
            return true;
        }
        return false;
    }

    private static boolean specialEliteMobLoot(final  LootTableLoadEvent event,String entityName){
        List<? extends String> specialEliteMobConfig = LHMiracleRoadConfig.COMMON.SPECIAL_ELITE_MOB.get();
        List<String> specialEliteMob = Lists.newArrayList();
        // 在数组中的每个元素前加上前缀
        for (String string : specialEliteMobConfig) {
            specialEliteMob.add(lootEntityPrefix + string);
        }

        if (specialEliteMob.contains(entityName)) {
            event.getTable().addPool(LootPool.lootPool()
                    .when(LootItemRandomChanceCondition.randomChance(LHMiracleRoadConfig.COMMON.SPECIAL_ELITE_LOOT_SOUL_ODDS.get().floatValue()))
                    .add(LootItem.lootTableItem(ItemsRegistry.EXHAUSTED_GENERAL_SOUL.get()))
                    .build());
            return true;
        }
        return false;
    }

    private static boolean liegeMobLoot(final  LootTableLoadEvent event,String entityName){
        List<? extends String> liegeMobConfig = LHMiracleRoadConfig.COMMON.LIEGE_MOB.get();
        List<String> liegeMob = Lists.newArrayList();
        // 在数组中的每个元素前加上前缀
        for (String string : liegeMobConfig) {
            liegeMob.add(lootEntityPrefix + string);
        }

        if (liegeMob.contains(entityName)) {
            event.getTable().addPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                    .when(LootItemRandomChanceCondition.randomChance(LHMiracleRoadConfig.COMMON.LIEGE_LOOT_SOUL_ODDS.get().floatValue()))
                    .add(LootItem.lootTableItem(ItemsRegistry.LIEGE_SOUL.get()))
                    .build());
            return true;
        }
        return false;
    }

    /**
     * 自定义实体掉落物品
     * @param event
     * @param name
     */
    private static void customEntityLoot(final  LootTableLoadEvent event, String name){
        //配置末影龙掉落遗忘之水
        if (event.getName().equals(EntityType.ENDER_DRAGON.getDefaultLootTable())){
            event.getTable().addPool(LootPool.lootPool().when(LootItemRandomChanceCondition.randomChance(LHMiracleRoadConfig.COMMON.ENDER_DRAGON_FORGET_WATER_ODDS.get().floatValue()))
                    .add(LootItem.lootTableItem(ItemsRegistry.FORGET_WATER.get()))
                    .build());
            //配置监守者掉落
        }else if (event.getName().equals(EntityType.WARDEN.getDefaultLootTable())){
            event.getTable().addPool(LootPool.lootPool()
                    .when(LootItemRandomChanceCondition.randomChance(0.075f))
                    .add(LootItem.lootTableItem(ItemsRegistry.GREEDY_GOLD_SERPENT_RING.get()))
                    .build());
            //配置凋灵掉落
        } else if (event.getName().equals(EntityType.WITHER.getDefaultLootTable())){
            event.getTable().addPool(LootPool.lootPool()
                    .when(LootItemRandomChanceCondition.randomChance(0.25f))
                    .add(LootItem.lootTableItem(ItemsRegistry.DESIRE_RING.get()))
                    .build());
        }
    }
}
