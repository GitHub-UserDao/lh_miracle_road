package dev.lhkongyu.lhmiracleroad.items.curio.bracelet;

import dev.lhkongyu.lhmiracleroad.config.curio.CurioConfig.Stat;
import com.google.common.collect.ImmutableMultimap;
import dev.lhkongyu.lhmiracleroad.attributes.LHMiracleRoadAttributes;
import dev.lhkongyu.lhmiracleroad.items.curio.BraceletItem;
import dev.lhkongyu.lhmiracleroad.items.curio.RingItem;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

import java.util.UUID;

public class LuckyBracelet {

    public static final double LUCK = 3;

    public static final double CRITICAL_HIT_RATE = 15;

    public static BraceletItem addAttributeModifier(){
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(LHMiracleRoadAttributes.CRITICAL_HIT_RATE, Stat.LUCKY_BRACELET_CRITICAL_HIT_RATE.modifier(UUID.fromString("083b9b40-cd06-bff4-6be7-3110d5112f34"), AttributeModifier.Operation.ADDITION));
        builder.put(Attributes.LUCK, Stat.LUCKY_BRACELET_LUCK.modifier(UUID.fromString("ff1a1dce-06d4-77ff-5119-a5b2ff4ae316"), AttributeModifier.Operation.ADDITION));
        return new BraceletItem(new Item.Properties().rarity(Rarity.RARE),builder.build());
    }

}
