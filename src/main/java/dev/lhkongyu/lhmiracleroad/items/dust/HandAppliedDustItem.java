package dev.lhkongyu.lhmiracleroad.items.dust;

import dev.lhkongyu.lhmiracleroad.LHMiracleRoad;
import dev.lhkongyu.lhmiracleroad.packet.DustCoatingAnimationMessage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = LHMiracleRoad.MODID)
public abstract class HandAppliedDustItem extends Item {
    public static final int RAISE_TICKS = 5;
    public static final int SWEEP_TICKS = 20;
    public static final int LOWER_TICKS = 10;
    public static final int COATING_TICKS = RAISE_TICKS + SWEEP_TICKS + LOWER_TICKS;
    private static final int SETTLE_LEAD_TICKS = 6;
    private static final Map<ServerPlayer, Coating> COATINGS = new HashMap<>();

    protected HandAppliedDustItem(Properties properties) {
        super(properties);
    }

    protected abstract boolean canApply(ItemStack target, long gameTime);

    protected abstract void apply(ItemStack target, long gameTime);

    protected abstract String animationColorKey();

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return new InteractionResultHolder<>(tryCoat(player, hand), player.getItemInHand(hand));
    }

    @SubscribeEvent
    public static void useOffhandDustFirst(PlayerInteractEvent.RightClickItem event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        Player player = event.getEntity();
        if (!(player.getOffhandItem().getItem() instanceof HandAppliedDustItem dust)) return;
        // Bows, crossbows and staves can consume the main-hand interaction before vanilla tries the offhand.
        InteractionResult result = dust.tryCoat(player, InteractionHand.OFF_HAND);
        if (result.consumesAction()) {
            event.setCancellationResult(result);
            event.setCanceled(true);
        }
    }

    public static boolean canCoatOtherHand(Player player) {
        ItemStack main = player.getMainHandItem();
        ItemStack offhand = player.getOffhandItem();
        return (main.getItem() instanceof HandAppliedDustItem mainDust && mainDust.canCoat(player, main, offhand))
                || (offhand.getItem() instanceof HandAppliedDustItem offhandDust && offhandDust.canCoat(player, offhand, main));
    }

    private boolean canCoat(Player player, ItemStack powder, ItemStack target) {
        return player.isAlive() && !player.isSpectator() && !player.isUsingItem()
                && powder.is(this) && !player.getCooldowns().isOnCooldown(this)
                && canApply(target, player.level().getGameTime());
    }

    private InteractionResult tryCoat(Player player, InteractionHand hand) {
        ItemStack powder = player.getItemInHand(hand);
        ItemStack target = player.getItemInHand(otherHand(hand));
        if (!canCoat(player, powder, target)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer && !COATINGS.containsKey(serverPlayer)) {
            long endTick = player.level().getGameTime() + COATING_TICKS;
            COATINGS.put(serverPlayer, new Coating(this, player.level(), hand, powder, target, endTick, false));
            DustCoatingAnimationMessage.play(serverPlayer, hand, powder, target.getItem(), animationColorKey());
        }
        return InteractionResult.CONSUME;
    }

    @SubscribeEvent
    public static void finishCoating(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        Coating coating = COATINGS.get(player);
        if (coating == null) return;
        long gameTime = player.level().getGameTime();
        if (coating.settled()) {
            if (player.level() != coating.level() || gameTime >= coating.endTick()) COATINGS.remove(player);
            return;
        }
        if (!coating.stillValid(player)) {
            COATINGS.remove(player);
            DustCoatingAnimationMessage.cancel(player, coating.powderHand());
            return;
        }

        if (gameTime < coating.endTick() - SETTLE_LEAD_TICKS) return;
        // Keep this use active through the recovery pose so another swipe cannot start early.
        COATINGS.put(player, coating.markSettled());
        coating.item().apply(coating.target(), gameTime);
        if (!player.getAbilities().instabuild) coating.powder().shrink(1);
        player.getInventory().setChanged();
        player.awardStat(Stats.ITEM_USED.get(coating.item()));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) COATINGS.remove(player);
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (event.getOriginal() instanceof ServerPlayer player) COATINGS.remove(player);
    }

    private static InteractionHand otherHand(InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    private record Coating(HandAppliedDustItem item, Level level, InteractionHand powderHand,
                           ItemStack powder, ItemStack target, long endTick, boolean settled) {
        boolean stillValid(ServerPlayer player) {
            return player.level() == level && player.getItemInHand(powderHand) == powder
                    && player.getItemInHand(otherHand(powderHand)) == target && item.canCoat(player, powder, target);
        }

        Coating markSettled() {
            return new Coating(item, level, powderHand, powder, target, endTick, true);
        }
    }
}
