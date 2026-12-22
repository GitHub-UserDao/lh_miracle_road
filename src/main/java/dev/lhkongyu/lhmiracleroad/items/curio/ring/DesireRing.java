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

/**
 * 欲望戒指 的饰品功能
 */
public class DesireRing {

    public static final double CRITICAL_HIT_DAMAGE = .25;

    public static final double CRITICAL_HIT_RATE = 10;

    public static final double DAMAGE_REDUCTION = -.05;

    public static RingItem addAttributeModifier(){
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(LHWeaponStrengthenAttributes.CRITICAL_HIT_DAMAGE, Stat.DESIRE_RING_CRITICAL_HIT_DAMAGE.modifier(UUID.fromString("ec347e65-4170-0671-11b4-73ea47966697"), AttributeModifier.Operation.ADDITION));
        builder.put(LHWeaponStrengthenAttributes.CRITICAL_HIT_RATE, Stat.DESIRE_RING_CRITICAL_HIT_RATE.modifier(UUID.fromString("69ac66f3-238c-660e-ed8a-6e0bd948cc12"), AttributeModifier.Operation.ADDITION));
        builder.put(LHWeaponStrengthenAttributes.DAMAGE_REDUCTION, Stat.DESIRE_RING_DAMAGE_REDUCTION.modifier(UUID.fromString("fb7437a1-d2cd-d96f-33a4-ddf27faa733f"), AttributeModifier.Operation.MULTIPLY_TOTAL));
        return new RingItem(new Item.Properties().rarity(Rarity.EPIC),builder.build());
    }

}
