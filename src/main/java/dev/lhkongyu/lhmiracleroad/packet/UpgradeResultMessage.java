package dev.lhkongyu.lhmiracleroad.packet;

import dev.lhkongyu.lhmiracleroad.client.screen.occupation.UpgradeInterfaceScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.UUID;
import java.util.function.Supplier;

public record UpgradeResultMessage(UUID playerId, UUID request, boolean success) {
    public UpgradeResultMessage(FriendlyByteBuf buf) {
        this(buf.readUUID(), buf.readUUID(), buf.readBoolean());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(playerId);
        buf.writeUUID(request);
        buf.writeBoolean(success);
    }

    public static void send(ServerPlayer player, UUID request, boolean success) {
        var result = new UpgradeResultMessage(player.getUUID(), request, success);
        if (success) PlayerChannel.channel.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), result);
        else PlayerChannel.sendToClient(result, player);
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> UpgradeInterfaceScreen.receiveResult(this));
        context.get().setPacketHandled(true);
    }
}
