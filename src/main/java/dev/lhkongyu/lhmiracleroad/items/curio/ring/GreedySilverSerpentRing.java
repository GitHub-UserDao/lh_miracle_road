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
 * 贪婪银蛇戒指 的饰品功能
 */
public class GreedySilverSerpentRing {

    public static final double SOUL_INCREASE = .3;

    public static RingItem addAttributeModifier(){
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(LHWeaponStrengthenAttributes.SOUL_INCREASE, Stat.GREEDY_SILVER_SERPENT_RING_SOUL_INCREASE.modifier(UUID.fromString("7bd3dcff-f220-1053-1047-bfbefbee7d7e"), AttributeModifier.Operation.MULTIPLY_BASE));
        return new RingItem(new Item.Properties().rarity(Rarity.EPIC),builder.build());
    }
}
