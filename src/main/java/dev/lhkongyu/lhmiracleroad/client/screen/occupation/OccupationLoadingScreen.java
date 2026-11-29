package dev.lhkongyu.lhmiracleroad.client.screen.occupation;

import dev.lhkongyu.lhmiracleroad.data.ClientData;
import dev.lhkongyu.lhmiracleroad.event.client.ClientEvents;
import dev.lhkongyu.lhmiracleroad.packet.PlayerChannel;
import dev.lhkongyu.lhmiracleroad.packet.PlayerOccupationMessage;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;

public final class OccupationLoadingScreen extends ReceivingLevelScreen {
    private static final int SYNC_GRACE_TICKS = 100;

    private final ClientPacketListener connection;
    private boolean terrainReady;
    private boolean occupationKnown;
    private boolean needsChoice;
    private int ticksWaitingForSync;
    private String pendingOccupation;

    public OccupationLoadingScreen(ClientPacketListener connection) {
        this.connection = connection;
    }

    public void receiveOccupation(String occupationId) {
        if (occupationKnown) return;
        occupationKnown = true;
        needsChoice = occupationId == null || occupationId.isBlank();
    }

    @Override
    public void tick() {
        if (minecraft.getConnection() != connection || !connection.getConnection().isConnected()) return;
        if (!terrainReady) super.tick();
        if (!occupationKnown || (needsChoice && ClientData.OCCUPATION_CATALOG.isEmpty())) {
            if (terrainReady && ++ticksWaitingForSync >= SYNC_GRACE_TICKS) {
                disconnect(occupationKnown ? "lhmiracleroad.gui.selection.no_occupations"
                        : "lhmiracleroad.gui.selection.sync_failed");
            }
            return;
        }
        if (needsChoice) {
            minecraft.setScreen(new OccupationChooseScreen(this::selectOccupation));
            return;
        }
        if (!terrainReady || minecraft.player == null || minecraft.level == null) return;

        String selection = pendingOccupation;
        pendingOccupation = null;
        super.onClose();
        if (selection != null && minecraft.getConnection() == connection && connection.getConnection().isConnected()) {
            PlayerChannel.sendToServer(new PlayerOccupationMessage(selection));
            ClientEvents.queueUpgradeHint();
        }
    }

    @Override
    public void onClose() {
        // Vanilla signals that the terrain screen can close, even if the choice isn't ready yet.
        terrainReady = true;
    }

    private void selectOccupation(String id) {
        pendingOccupation = id;
        needsChoice = false;
        minecraft.setScreen(this);
    }

    private void disconnect(String reason) {
        connection.getConnection().disconnect(Component.translatable(reason));
    }
}
