package dev.lhkongyu.lhmiracleroad.items.curio.ring;

import dev.lhkongyu.lhmiracleroad.config.curio.CurioConfig.Stat;
import com.google.common.collect.ImmutableMultimap;
import dev.lhkongyu.lhweaponstrengthen.attributes.LHWeaponStrengthenAttributes;
import dev.lhkongyu.lhmiracleroad.items.curio.RingItem;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

import java.util.UUID;

/**
 * 贪婪金蛇戒指 的饰品功能
 */
public class GreedyGoldSerpentRing {

    public static final double SOUL_INCREASE = .15;

    public static final double LUCK = 3;

    public static final double CRITICAL_HIT_RATE = 10;

    public static RingItem addAttributeModifier(){
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(LHWeaponStrengthenAttributes.SOUL_INCREASE, Stat.GREEDY_GOLD_SERPENT_RING_SOUL_INCREASE.modifier(UUID.fromString("018a834b-ae02-0854-07c5-ceb6aeee1113"), AttributeModifier.Operation.MULTIPLY_BASE));
        builder.put(Attributes.LUCK, Stat.GREEDY_GOLD_SERPENT_RING_LUCK.modifier(UUID.fromString("cbf2fbbe-2786-471e-ad63-8d53cbb645bf"), AttributeModifier.Operation.ADDITION));
        builder.put(LHWeaponStrengthenAttributes.CRITICAL_HIT_RATE, Stat.GREEDY_GOLD_SERPENT_RING_CRITICAL_HIT_RATE.modifier(UUID.fromString("67f20c7d-07cb-4828-8111-24f7fc5a79b7"), AttributeModifier.Operation.ADDITION));
        return new RingItem(new Item.Properties().rarity(Rarity.EPIC),builder.build());
    }
}
