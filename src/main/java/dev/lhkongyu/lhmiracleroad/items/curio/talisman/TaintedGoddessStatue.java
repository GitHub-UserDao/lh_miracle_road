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

public class TaintedGoddessStatue {

    public static final double ABNORMAL_BUILDUP = .5;

    public static final double ABNORMAL_DAMAGE = .15;

    public static TalismanItem addAttributeModifier(){
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(LHWeaponStrengthenAttributes.ABNORMAL_FROST_BUILDUP, Stat.TAINTED_GODDESS_STATUE_ABNORMAL_BUILDUP.modifier(UUID.fromString("51dff2d0-06d5-4c8d-9cca-eb58ad9fbe85"), AttributeModifier.Operation.MULTIPLY_BASE));
        builder.put(LHWeaponStrengthenAttributes.ABNORMAL_POISON_BUILDUP, Stat.TAINTED_GODDESS_STATUE_ABNORMAL_BUILDUP.modifier(UUID.fromString("32196a24-285c-4cf5-aa17-57e96d5f752f"), AttributeModifier.Operation.MULTIPLY_BASE));
        builder.put(LHWeaponStrengthenAttributes.ABNORMAL_BURN_BUILDUP, Stat.TAINTED_GODDESS_STATUE_ABNORMAL_BUILDUP.modifier(UUID.fromString("277754ac-1e81-4460-a021-e29d191227d2"), AttributeModifier.Operation.MULTIPLY_BASE));
        builder.put(LHWeaponStrengthenAttributes.ABNORMAL_BLEED_BUILDUP, Stat.TAINTED_GODDESS_STATUE_ABNORMAL_BUILDUP.modifier(UUID.fromString("8a64d211-91d5-4451-98e2-bc47e6b7488d"), AttributeModifier.Operation.MULTIPLY_BASE));
        builder.put(LHWeaponStrengthenAttributes.ABNORMAL_SAKURA_SLASH_BUILDUP, Stat.TAINTED_GODDESS_STATUE_ABNORMAL_BUILDUP.modifier(UUID.fromString("6f07a435-8435-4db4-bbda-84857c944a28"), AttributeModifier.Operation.MULTIPLY_BASE));

        builder.put(LHWeaponStrengthenAttributes.ABNORMAL_DAMAGE, Stat.TAINTED_GODDESS_STATUE_ABNORMAL_DAMAGE.modifier(UUID.fromString("8d47d419-726e-475d-a004-5feb22238c95"), AttributeModifier.Operation.MULTIPLY_BASE));
        return new TalismanItem(new Item.Properties().rarity(Rarity.UNCOMMON),builder.build());
    }
}
