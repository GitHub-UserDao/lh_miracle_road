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
 * 无尽欲望 的饰品功能
 */
public class EndlessDesire {

    public static final double CRITICAL_HIT_DAMAGE = .5;

    public static final double CRITICAL_HIT_RATE = 25;

    public static final double DAMAGE_REDUCTION = -.12;

    public static RingItem addAttributeModifier(){
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(LHWeaponStrengthenAttributes.CRITICAL_HIT_DAMAGE, Stat.ENDLESS_DESIRE_CRITICAL_HIT_DAMAGE.modifier(UUID.fromString("0172ce72-519c-034a-0b13-0741bb3cac56"), AttributeModifier.Operation.ADDITION));
        builder.put(LHWeaponStrengthenAttributes.CRITICAL_HIT_RATE, Stat.ENDLESS_DESIRE_CRITICAL_HIT_RATE.modifier(UUID.fromString("5ebd404f-b94f-c286-38f5-38eecbf9d341"), AttributeModifier.Operation.ADDITION));
        builder.put(LHWeaponStrengthenAttributes.DAMAGE_REDUCTION, Stat.ENDLESS_DESIRE_DAMAGE_REDUCTION.modifier(UUID.fromString("1f3b0a36-90a7-4ca9-ea21-a7ffdadf7b95"), AttributeModifier.Operation.MULTIPLY_TOTAL));
        return new RingItem(new Item.Properties().rarity(Rarity.UNCOMMON),builder.build());
    }

}
