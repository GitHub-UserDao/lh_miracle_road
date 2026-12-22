package dev.lhkongyu.lhmiracleroad.items.curio.talisman;

import dev.lhkongyu.lhmiracleroad.config.curio.CurioConfig.Stat;
import com.google.common.collect.ImmutableMultimap;
import dev.lhkongyu.lhweaponstrengthen.attributes.LHWeaponStrengthenAttributes;
import dev.lhkongyu.lhmiracleroad.items.curio.TalismanItem;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

import java.util.UUID;

public class FrostTalisman {

    public static final double ABNORMAL_BUILDUP = .6;

    public static final double ABNORMAL_DAMAGE = .2;

    public static TalismanItem addAttributeModifier(){
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(LHWeaponStrengthenAttributes.ABNORMAL_FROST_BUILDUP, Stat.FROST_TALISMAN_ABNORMAL_BUILDUP.modifier(UUID.fromString("af6b60eb-c678-4c6c-91c2-9ce3b90959fa"), AttributeModifier.Operation.MULTIPLY_BASE));
        builder.put(LHWeaponStrengthenAttributes.ABNORMAL_FROST_DAMAGE, Stat.FROST_TALISMAN_ABNORMAL_DAMAGE.modifier(UUID.fromString("96afa293-46b3-4022-af12-e0d0da7f2266"), AttributeModifier.Operation.MULTIPLY_BASE));
        return new TalismanItem(new Item.Properties().rarity(Rarity.EPIC),builder.build());
    }
}
