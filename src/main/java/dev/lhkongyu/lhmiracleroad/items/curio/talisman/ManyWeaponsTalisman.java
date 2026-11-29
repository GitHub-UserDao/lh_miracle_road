package dev.lhkongyu.lhmiracleroad.items.curio.talisman;

import dev.lhkongyu.lhmiracleroad.config.curio.CurioConfig.Stat;
import com.google.common.collect.ImmutableMultimap;
import dev.lhkongyu.lhmiracleroad.attributes.LHMiracleRoadAttributes;
import dev.lhkongyu.lhmiracleroad.items.curio.RingItem;
import dev.lhkongyu.lhmiracleroad.items.curio.TalismanItem;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

import java.util.UUID;

public class ManyWeaponsTalisman {

    public static final double BURDEN = .35;

    public static TalismanItem addAttributeModifier(){
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(LHMiracleRoadAttributes.BURDEN, Stat.MANY_WEAPONS_TALISMAN_BURDEN.modifier(UUID.fromString("57ddff89-6642-91bc-7e2f-655effcba86d"), AttributeModifier.Operation.MULTIPLY_BASE));

        return new TalismanItem(new Item.Properties().rarity(Rarity.EPIC),builder.build());
    }
}
