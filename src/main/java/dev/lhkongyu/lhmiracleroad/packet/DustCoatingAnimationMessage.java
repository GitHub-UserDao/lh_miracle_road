package dev.lhkongyu.lhmiracleroad.packet;

import dev.lhkongyu.lhmiracleroad.client.render.DustCoatingAnimation;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.UUID;
import java.util.function.Supplier;

public record DustCoatingAnimationMessage(int playerId, UUID playerUuid, InteractionHand powderHand,
                                         ItemStack powder, int weaponId, String gem) {
    public DustCoatingAnimationMessage(FriendlyByteBuf buffer) {
        this(buffer.readVarInt(), buffer.readUUID(), buffer.readEnum(InteractionHand.class),
                buffer.readItem(), buffer.readVarInt(), buffer.readUtf(24));
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(playerId);
        buffer.writeUUID(playerUuid);
        buffer.writeEnum(powderHand);
        buffer.writeItem(powder);
        buffer.writeVarInt(weaponId);
        buffer.writeUtf(gem, 24);
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> DustCoatingAnimation.start(this));
        context.get().setPacketHandled(true);
    }

    public static void play(ServerPlayer player, InteractionHand powderHand, ItemStack powder, Item weapon, String gem) {
        send(player, powderHand, powder.copyWithCount(1), Item.getId(weapon), gem);
    }

    public static void cancel(ServerPlayer player, InteractionHand powderHand) {
        send(player, powderHand, ItemStack.EMPTY, 0, "");
    }

    private static void send(ServerPlayer player, InteractionHand powderHand, ItemStack powder, int weaponId, String gem) {
        PlayerChannel.channel.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new DustCoatingAnimationMessage(player.getId(), player.getUUID(), powderHand, powder, weaponId, gem));
    }
}
