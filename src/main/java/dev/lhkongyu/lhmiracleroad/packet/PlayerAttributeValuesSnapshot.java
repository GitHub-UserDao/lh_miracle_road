package dev.lhkongyu.lhmiracleroad.packet;

import dev.lhkongyu.lhmiracleroad.client.screen.occupation.UpgradeInterfaceScreen;
import dev.lhkongyu.lhmiracleroad.config.ShowGuiAttributeConfig;
import dev.lhkongyu.lhmiracleroad.capability.PlayerOccupationAttributeProvider;
import dev.lhkongyu.lhmiracleroad.config.ShowGuiAttributeConfig.ValueType;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

public record PlayerAttributeValuesSnapshot(List<AttributeValue> values) {

    public PlayerAttributeValuesSnapshot(FriendlyByteBuf buffer) {
        this(buffer.readList(AttributeValue::new));
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeCollection(values, (buf, attribute) -> {
            buf.writeResourceLocation(attribute.id());
            buf.writeUtf(attribute.value());
            buf.writeEnum(attribute.format());
            buf.writeDouble(attribute.base());
            buf.writeDouble(attribute.defaultValue());
            buf.writeCollection(attribute.modifiers(), (out, modifier) -> {
                out.writeUtf(modifier.key());
                out.writeEnum(modifier.operation());
                out.writeDouble(modifier.amount());
            });
        });
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHandler.apply(values));
        supplier.get().setPacketHandled(true);
    }

    public static void send(ServerPlayer player) {
        AttributeMap attributes = player.getAttributes();
        AttributeSupplier defaults = DefaultAttributes.getSupplier(EntityType.PLAYER);
        // 只传职业修饰符的替换键，其余修饰符保留运算方式和数值，无需同步来源。
        Map<UUID, String> keys = new HashMap<>();
        player.getCapability(PlayerOccupationAttributeProvider.PLAYER_OCCUPATION_ATTRIBUTE_PROVIDER)
                .ifPresent(data -> data.getAttributeModifier().forEach((key, modifier) -> keys.put(modifier.getId(), key)));
        Set<ResourceLocation> shownIds = new HashSet<>();
        List<AttributeValue> values = new ArrayList<>();
        for (ShowGuiAttributeConfig.Entry entry : ShowGuiAttributeConfig.entries()) {
            Attribute attribute = ShowGuiAttributeConfig.resolveAttribute(entry.attribute());
            if (attribute == null || !attributes.hasAttribute(attribute)) continue;

            ResourceLocation id = ForgeRegistries.ATTRIBUTES.getKey(attribute);
            if (id == null || !shownIds.add(id)) continue;

            double defaultValue = defaults != null && defaults.hasAttribute(attribute)
                    ? defaults.getBaseValue(attribute) : attribute.getDefaultValue();
            AttributeInstance instance = attributes.getInstance(attribute);
            if (instance == null) continue;
            List<ModifierValue> modifiers = instance.getModifiers().stream()
                    .map(m -> new ModifierValue(keys.getOrDefault(m.getId(), ""), m.getOperation(), m.getAmount())).toList();
            values.add(new AttributeValue(id, entry.valueType().format(displayValue(instance), defaultValue),
                    entry.valueType(), instance.getBaseValue(), defaultValue, modifiers));
        }
        PlayerChannel.sendToClient(new PlayerAttributeValuesSnapshot(values), player);
    }

    private static double displayValue(AttributeInstance instance) {
        double actualValue = instance.getValue();
        if (actualValue != 0.0 || instance.getBaseValue() != 0.0) return actualValue;

        double flatBonus = 0.0;
        for (AttributeModifier modifier : instance.getModifiers(AttributeModifier.Operation.ADDITION)) {
            flatBonus += modifier.getAmount();
        }
        if (flatBonus != 0.0) return actualValue;

        // 直接累计相对于基础倍率 1 的额外加成，避免最后再减去 1。
        double bonus = 0.0;
        for (AttributeModifier modifier : instance.getModifiers(AttributeModifier.Operation.MULTIPLY_BASE)) {
            bonus += modifier.getAmount();
        }
        for (AttributeModifier modifier : instance.getModifiers(AttributeModifier.Operation.MULTIPLY_TOTAL)) {
            bonus += (1.0 + bonus) * modifier.getAmount();
        }
        return bonus;
    }

    public record ModifierValue(String key, AttributeModifier.Operation operation, double amount) {
        private ModifierValue(FriendlyByteBuf buf) {
            this(buf.readUtf(), buf.readEnum(AttributeModifier.Operation.class), buf.readDouble());
        }
    }

    public record AttributeValue(ResourceLocation id, String value, ValueType format, double base,
                                 double defaultValue, List<ModifierValue> modifiers) {
        private AttributeValue(FriendlyByteBuf buffer) {
            this(buffer.readResourceLocation(), buffer.readUtf(), buffer.readEnum(ValueType.class),
                    buffer.readDouble(), buffer.readDouble(), buffer.readList(ModifierValue::new));
        }

        // 在独立实例上替换本次加点涉及的职业奖励，保留装备、药水和其他模组的修饰符。
        public String preview(Attribute attribute, Map<String, ModifierValue> changes) {
            if (changes.isEmpty()) return value;
            AttributeInstance copy = new AttributeInstance(attribute, ignored -> {});
            copy.setBaseValue(base);
            for (ModifierValue mod : modifiers) {
                if (!changes.containsKey(mod.key())) add(copy, mod);
            }
            changes.values().forEach(mod -> add(copy, mod));
            return format.format(displayValue(copy), defaultValue);
        }

        private static void add(AttributeInstance copy, ModifierValue mod) {
            if (mod.amount() != 0) copy.addTransientModifier(new AttributeModifier(
                    UUID.randomUUID(), "Upgrade preview", mod.amount(), mod.operation()));
        }
    }

    private static final class ClientHandler {
        private static void apply(List<AttributeValue> values) {
            if (Minecraft.getInstance().screen instanceof UpgradeInterfaceScreen screen) {
                screen.setAttributeValues(values);
            }
        }
    }
}
