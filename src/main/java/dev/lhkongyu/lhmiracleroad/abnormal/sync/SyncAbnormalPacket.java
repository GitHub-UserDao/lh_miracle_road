package dev.lhkongyu.lhmiracleroad.abnormal.sync;

import dev.lhkongyu.lhmiracleroad.abnormal.AbnormalType;
import dev.lhkongyu.lhmiracleroad.abnormal.capability.AbnormalProvider;
import dev.lhkongyu.lhmiracleroad.abnormal.capability.IAbnormalCapability;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;
import javax.annotation.Nullable;

public class SyncAbnormalPacket {

    private final int entityId;

    private final int bleedMaxBuildup;
    private final int frostMaxBuildup;
    private final int poisonMaxBuildup;
    private final int burnMaxBuildup;

    private final float bleed;
    private final float frost;
    private final float poison;
    private final float burn;
    @Nullable
    private final AbnormalType triggeredType;

    public SyncAbnormalPacket(
            int entityId,
            int bleedMaxBuildup,
            int frostMaxBuildup,
            int poisonMaxBuildup,
            int burnMaxBuildup,
            float bleed,
            float frost,
            float poison,
            float burn,
            @Nullable AbnormalType triggeredType
    ) {
        this.entityId = entityId;
        this.bleedMaxBuildup = bleedMaxBuildup;
        this.frostMaxBuildup = frostMaxBuildup;
        this.poisonMaxBuildup = poisonMaxBuildup;
        this.burnMaxBuildup = burnMaxBuildup;
        this.bleed = bleed;
        this.frost = frost;
        this.poison = poison;
        this.burn = burn;
        this.triggeredType = triggeredType;
    }

    public static void encode(
            SyncAbnormalPacket packet,
            FriendlyByteBuf buf
    ) {
        buf.writeInt(packet.entityId);

        buf.writeInt(packet.bleedMaxBuildup);
        buf.writeInt(packet.frostMaxBuildup);
        buf.writeInt(packet.poisonMaxBuildup);
        buf.writeInt(packet.burnMaxBuildup);

        buf.writeFloat(packet.bleed);
        buf.writeFloat(packet.frost);
        buf.writeFloat(packet.poison);
        buf.writeFloat(packet.burn);
        buf.writeBoolean(packet.triggeredType != null);
        if (packet.triggeredType != null) buf.writeEnum(packet.triggeredType);
    }

    public static SyncAbnormalPacket decode(
            FriendlyByteBuf buf
    ) {
        return new SyncAbnormalPacket(
                buf.readInt(),
                buf.readInt(),
                buf.readInt(),
                buf.readInt(),
                buf.readInt(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readBoolean() ? buf.readEnum(AbnormalType.class) : null
        );
    }

    public static void handle(SyncAbnormalPacket packet, Supplier<NetworkEvent.Context> supplier) {

        NetworkEvent.Context context = supplier.get();

        context.enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();

            if (mc.level == null) return;

            Entity entity = mc.level.getEntity(packet.entityId);

            if (!(entity instanceof LivingEntity living)) return;

            living.getCapability(AbnormalProvider.CAPABILITY).ifPresent(cap -> packet.applyTo(cap, Util.getMillis()));
        });

        context.setPacketHandled(true);
    }

    private void applyTo(IAbnormalCapability cap, long now) {
        cap.get(AbnormalType.BLEED).maxBuildup = bleedMaxBuildup;
        cap.get(AbnormalType.BLEED).buildup = bleed;
        cap.get(AbnormalType.FROST).maxBuildup = frostMaxBuildup;
        cap.get(AbnormalType.FROST).buildup = frost;
        cap.get(AbnormalType.POISON).maxBuildup = poisonMaxBuildup;
        cap.get(AbnormalType.POISON).buildup = poison;
        cap.get(AbnormalType.BURN).maxBuildup = burnMaxBuildup;
        cap.get(AbnormalType.BURN).buildup = burn;
        if (triggeredType != null) cap.get(triggeredType).lastTriggerMillis = now;
    }
}
