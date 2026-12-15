package dev.lhkongyu.lhmiracleroad.items.skill;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public interface WeaponSkillItem {
    // Keep the original key ID so existing remaps in options.txt still apply.
    String KEY_ID = "key.lhmiracleroad.hammer_slam";

    /** Checks weapon-specific conditions on both the client and the server. */
    default boolean canUseSkill(Player player, ItemStack stack) {
        return true;
    }

    /** Runs the skill on the server after the main-hand item has been validated. */
    void useSkill(ServerPlayer player, ItemStack stack);

    static boolean canActivate(Player player) {
        ItemStack stack = player.getMainHandItem();
        return stack.getItem() instanceof WeaponSkillItem skill && canActivate(player, stack, skill);
    }

    static void activate(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (stack.getItem() instanceof WeaponSkillItem skill && canActivate(player, stack, skill)) {
            skill.useSkill(player, stack);
        }
    }

    private static boolean canActivate(Player player, ItemStack stack, WeaponSkillItem skill) {
        return player.isAlive() && !player.isSpectator() && !player.isUsingItem()
                && !player.getCooldowns().isOnCooldown(stack.getItem()) && skill.canUseSkill(player, stack);
    }
}
