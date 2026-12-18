package dev.lhkongyu.lhmiracleroad.packet;

import dev.lhkongyu.lhmiracleroad.capability.PlayerOccupationAttributeProvider;
import dev.lhkongyu.lhmiracleroad.tool.PlayerAttributeTool;
import dev.lhkongyu.lhmiracleroad.tool.SyncTool;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

public record PlayerAttributePointsMessage(UUID request, String occupationId, int level, Map<String, Integer> changes) {
    public PlayerAttributePointsMessage(FriendlyByteBuf buf) {
        this(buf.readUUID(), buf.readUtf(), buf.readVarInt(), readChanges(buf));
    }

    private static Map<String, Integer> readChanges(FriendlyByteBuf buf) {
        int size = buf.readVarInt();
        if (size < 1 || size > PlayerAttributeTool.MAX_BATCH) throw new IllegalArgumentException("Invalid upgrade size");
        Map<String, Integer> changes = new LinkedHashMap<>();
        for (int i = 0; i < size; i++) {
            if (changes.put(buf.readUtf(), buf.readVarInt()) != null) throw new IllegalArgumentException("Duplicate attribute");
        }
        return changes;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(request);
        buf.writeUtf(occupationId);
        buf.writeVarInt(level);
        buf.writeVarInt(changes.size());
        changes.forEach((id, count) -> {
            buf.writeUtf(id);
            buf.writeVarInt(count);
        });
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        ServerPlayer player = context.getSender();
        if (player != null) {
            var data = player.getCapability(PlayerOccupationAttributeProvider.PLAYER_OCCUPATION_ATTRIBUTE_PROVIDER).orElse(null);
            boolean success = player.isAlive() && data != null
                    && PlayerAttributeTool.applyUpgrades(player, data, occupationId, level, changes);
            if (data != null) SyncTool.synchronizationClient(data, player);
            UpgradeResultMessage.send(player, request, success);
        }
        context.setPacketHandled(true);
    }
}
