package dev.lhkongyu.lhmiracleroad.event;

import dev.lhkongyu.lhmiracleroad.LHMiracleRoad;
import dev.lhkongyu.lhmiracleroad.items.dust.DustInfusion;
import dev.lhkongyu.lhmiracleroad.packet.PlayerChannel;
import dev.lhkongyu.lhmiracleroad.packet.ProjectileTrailMessage;
import dev.lhkongyu.lhmiracleroad.renderType.ItemOutlineColor;
import dev.lhkongyu.lhmiracleroad.tool.GemTool;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = LHMiracleRoad.MODID)
public final class ProjectileTrailEvents {
    private static final String GEM_KEY = "lhmiracleroad:projectile_gem";

    private ProjectileTrailEvents() {}

    public static String visualGem(Entity directEntity) {
        return directEntity instanceof Projectile projectile ? projectile.getPersistentData().getString(GEM_KEY) : "";
    }

    public static void attachGem(Entity entity, ItemStack weapon) {
        if (!(entity instanceof Projectile projectile) || entity.level().isClientSide) return;
        // The last shot can break the weapon before spawning the projectile; its tag is still valid.
        long gameTime = entity.level().getGameTime();
        DustInfusion.snapshotProjectile(projectile, DustInfusion.getActive(weapon, gameTime));
        String gem = GemTool.getVisualInfusion(weapon, gameTime);
        if (ItemOutlineColor.getColor(gem) != 0) {
            entity.getPersistentData().putString(GEM_KEY, gem);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (!(event.getEntity() instanceof ServerPlayer watcher) || !(event.getTarget() instanceof Projectile projectile)) return;
        String gem = projectile.getPersistentData().getString(GEM_KEY);
        if (ItemOutlineColor.getColor(gem) != 0) {
            PlayerChannel.sendToClient(new ProjectileTrailMessage(projectile.getId(), projectile.getUUID(), gem), watcher);
        }
    }
}
