package dev.lhkongyu.lhmiracleroad.config.editor;

import dev.lhkongyu.lhweaponstrengthen.api.*;
import dev.lhkongyu.lhweaponstrengthen.config.strengthen.StrengthenConfig;
import dev.lhkongyu.lhweaponstrengthen.registry.ItemsRegistry;
import net.minecraft.gametest.framework.*;
import net.minecraftforge.gametest.*;
import net.minecraftforge.fml.loading.FMLPaths;

@GameTestHolder("lhmiracleroad")
@PrefixGameTestTemplate(false)
public class SplitGameTests {
    @GameTest(template = "empty")
    public static void verifySplit(GameTestHelper test) throws Exception {
        test.assertTrue(SkillRegistry.find(ItemsRegistry.HAMMER_IRON.get().getDefaultInstance()) != null, "Hammer skill");
        test.assertTrue(StrengthenConfig.soulCost(25) == 10000, "Default final upgrade cost");
        var root = FMLPaths.CONFIGDIR.get();
        for (var key : ConfigSection.values()) {
            if (!key.enabled() || key == ConfigSection.CLIENT) continue;
            var storage = new ConfigEditorStorage(key == ConfigSection.COMMON ? root : root.resolve("lhmiracleroad"));
            test.assertTrue(storage.read(key).document() != null, "Missing section " + key);
        }
        var stone = dev.lhkongyu.lhmiracleroad.registry.ItemsRegistry.MYSTERIOUS_RUNESTONE.get();
        test.assertTrue(PodiumApi.accepts(stone.getDefaultInstance()), "Runestone registration");
        test.assertTrue(PodiumApi.currency().price(1001) == 1001, "Soul cost");
        test.assertTrue(!ConfigSection.STRENGTHEN.enabled(), "Core sections leaked");
        test.assertTrue(!dev.lhkongyu.lhmiracleroad.config.occupation.OccupationConfig.getAttributeTypeIds().isEmpty(), "Classes");
        var player = net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(test.getLevel());
        player.experienceLevel = 10;
        var menu = new dev.lhkongyu.lhweaponstrengthen.client.screen.weaponPodium.WeaponPodiumMenu(
                1, player.getInventory(), net.minecraft.world.inventory.ContainerLevelAccess.NULL);
        menu.getSlot(0).set(net.minecraft.world.item.Items.IRON_SWORD.getDefaultInstance());
        menu.getSlot(1).set(ItemsRegistry.METEORIC_IRON_FRAGMENT.get().getDefaultInstance());
        menu.getSlot(2).set(ItemsRegistry.HAMMER_IRON.get().getDefaultInstance());
        menu.createResult();
        test.assertTrue(!menu.getSlot(3).hasItem(), "XP cannot pay for souls");
        var data = player.getCapability(dev.lhkongyu.lhmiracleroad.capability.PlayerOccupationAttributeProvider.PLAYER_OCCUPATION_ATTRIBUTE_PROVIDER).resolve().orElseThrow();
        data.setOccupationExperience(6000);
        menu.createResult();
        test.assertTrue(menu.getDisplayCost() == 200 && menu.getSlot(3).hasItem(), "Soul preview " + menu.getError());
        menu.getSlot(1).set(stone.getDefaultInstance());
        menu.getSlot(2).set(ItemsRegistry.HAMMER_NETHERITE.get().getDefaultInstance());
        menu.createResult();
        test.assertTrue(menu.isProcessReady() && menu.getDisplayCost() == 5000, "Stone preview " + menu.getError());
        test.succeed();
    }
}
