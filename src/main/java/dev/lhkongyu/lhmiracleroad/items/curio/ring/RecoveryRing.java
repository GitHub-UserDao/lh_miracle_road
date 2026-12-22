package dev.lhkongyu.lhmiracleroad.items.curio.ring;

import dev.lhkongyu.lhmiracleroad.config.curio.CurioConfig.Stat;
import com.google.common.collect.ImmutableMultimap;
import dev.lhkongyu.lhweaponstrengthen.attributes.LHWeaponStrengthenAttributes;
import dev.lhkongyu.lhmiracleroad.items.curio.RingItem;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

import java.util.UUID;

public class RecoveryRing {

    public static final double HEALING = .5;

    public static RingItem addAttributeModifier(){
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(LHWeaponStrengthenAttributes.HEALING, Stat.RECOVERY_RING_HEALING.modifier(UUID.fromString("93d5940a-4987-41a4-a5fb-e59c6ab66bb8"), AttributeModifier.Operation.MULTIPLY_BASE));
        return new RingItem(new Item.Properties().rarity(Rarity.RARE),builder.build());
    }
}
