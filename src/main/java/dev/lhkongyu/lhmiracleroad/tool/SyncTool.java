package dev.lhkongyu.lhmiracleroad.tool;

import com.google.gson.JsonObject;
import dev.lhkongyu.lhmiracleroad.capability.PlayerOccupationAttribute;
import dev.lhkongyu.lhmiracleroad.packet.ClientOccupationMessage;
import dev.lhkongyu.lhmiracleroad.packet.ClientSoulMessage;
import dev.lhkongyu.lhmiracleroad.packet.PlayerChannel;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

public class SyncTool {

    /**
     * 将服务端信息同步至客户端信息中
     *
     * @param playerOccupationAttribute
     * @param player
     */
    public static void synchronizationClient(PlayerOccupationAttribute playerOccupationAttribute, ServerPlayer player) {
        UUID playerUUID = player.getUUID();
        JsonObject playerOccupationAttributeObject = playerOccupationAttribute.getPlayerOccupationAttribute(playerUUID);
        ClientOccupationMessage message = new ClientOccupationMessage(playerOccupationAttributeObject);
        PlayerChannel.sendToClient(message, player);
    }

    /**
     * 同步获取的灵魂
     * @param occupationExperience
     * @param player
     * @param soulStart
     */
    public static void synchronizationSoul(long occupationExperience, ServerPlayer player, long soulStart) {
        synchronizationSoul(occupationExperience, player, soulStart, null);
    }

    public static void synchronizationSoul(long occupationExperience, ServerPlayer player, long soulStart, Integer points) {
        UUID playerUUID = player.getUUID();
        JsonObject playerOccupationAttributeObject = new JsonObject();
        playerOccupationAttributeObject.addProperty("playerUUID",playerUUID.toString());
        playerOccupationAttributeObject.addProperty("occupationExperience",occupationExperience);
        playerOccupationAttributeObject.addProperty("soulStart",soulStart);
        if (points != null) playerOccupationAttributeObject.addProperty("points", points);
        ClientSoulMessage message = new ClientSoulMessage(playerOccupationAttributeObject);
        PlayerChannel.sendToClient(message, player);
    }
}
