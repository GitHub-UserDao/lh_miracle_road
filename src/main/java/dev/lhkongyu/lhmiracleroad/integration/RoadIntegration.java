package dev.lhkongyu.lhmiracleroad.integration;

import dev.lhkongyu.lhweaponstrengthen.api.*;


import dev.lhkongyu.lhmiracleroad.capability.PlayerOccupationAttributeProvider;
import dev.lhkongyu.lhmiracleroad.data.loot.LootEquipmentUpgrades;
import dev.lhkongyu.lhmiracleroad.event.PlayerForgeEvent;
import dev.lhkongyu.lhmiracleroad.tool.*;
import dev.lhkongyu.lhweaponstrengthen.client.screen.weaponPodium.WeaponPodiumError;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.resources.ResourceLocation;

public final class RoadIntegration {
    public static void register() {
        PlayerForgeEvent.connect();
        // 每次计算时读取奇迹之路的当前击杀公式，配置重载后立即生效。
        CombatHooks.registerSoulDamageScore(LHMiracleRoadTool::evaluateSoulReward);
        PodiumApi.registerLoot(LootEquipmentUpgrades::apply);
        PodiumApi.Currency souls = new PodiumApi.Currency() {
            public long balance(Player player) {
                return player.getCapability(PlayerOccupationAttributeProvider.PLAYER_OCCUPATION_ATTRIBUTE_PROVIDER)
                        .map(data -> data.getOccupationExperience()).orElse(0L);
            }
            public void pay(ServerPlayer player, int cost) {
                player.getCapability(PlayerOccupationAttributeProvider.PLAYER_OCCUPATION_ATTRIBUTE_PROVIDER).ifPresent(data -> {
                    long previous = data.getOccupationExperience();
                    data.reduceOccupationExperience(cost);
                    SyncTool.synchronizationSoul(data.getOccupationExperience(), player, previous);
                });
            }
            public Component insufficient() {
                return Component.translatable("tooltip.lhweaponstrengthen.weapon_podium.soul_not_sufficient");
            }
        };
        PodiumApi.registerCurrency(souls);
        CombatHooks.registerSoulBalance(souls::balance);
        PodiumApi.register(new ResourceLocation("lhmiracleroad","mysterious_runestone"), new PodiumApi.Process() {
            public int cost(ItemStack base) { return 5000; }
            public WeaponPodiumError validate(ItemStack base, ItemStack hammer) {
                if (!LHMiracleRoadTool.itemIsWeaponsAndEquipmentAll(base)) return WeaponPodiumError.NOT_STRENGTHEN;
                if (!hammer.is(dev.lhkongyu.lhweaponstrengthen.registry.ItemsRegistry.HAMMER_NETHERITE.get()) && !hammer.is(dev.lhkongyu.lhweaponstrengthen.registry.ItemsRegistry.HAMMER_ANCIENT.get()))
                    return WeaponPodiumError.HAMMER_LEVEL_LOW;
                return canClean(base) ? WeaponPodiumError.HAS_OCCUPATION_BONUS : WeaponPodiumError.NONE;
            }
            public ItemStack roll(ItemStack copy, Player player) {
                var rolled = LootEquipmentUpgrades.rollOccupationBonus(copy, player.getRandom(), player.getLuck());
                return canClean(rolled) ? rolled : ItemStack.EMPTY;
            }
            public boolean canClean(ItemStack stack) { return stack.getTagElement(EquipmentLevelBonus.TAG) != null; }
            public void clean(ItemStack stack) { stack.removeTagKey(EquipmentLevelBonus.TAG); }
            public Component hint() { return Component.translatable("tooltip.hint.lhweaponstrengthen.weapon_podium.runestone"); }
        });
    }
}
