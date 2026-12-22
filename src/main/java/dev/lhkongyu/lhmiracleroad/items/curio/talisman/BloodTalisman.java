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

public class BloodTalisman {

    public static final double ABNORMAL_BUILDUP = .6;

    public static final double ABNORMAL_DAMAGE = .2;

    public static TalismanItem addAttributeModifier(){
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(LHWeaponStrengthenAttributes.ABNORMAL_BLEED_BUILDUP, Stat.BLOOD_TALISMAN_ABNORMAL_BUILDUP.modifier(UUID.fromString("8b2a6bbc-b590-41da-8d72-4a4cecefc395"), AttributeModifier.Operation.MULTIPLY_BASE));
        builder.put(LHWeaponStrengthenAttributes.ABNORMAL_BLEED_DAMAGE, Stat.BLOOD_TALISMAN_ABNORMAL_DAMAGE.modifier(UUID.fromString("65fa299e-4727-48b3-909d-f6854475b0ca"), AttributeModifier.Operation.MULTIPLY_BASE));
        return new TalismanItem(new Item.Properties().rarity(Rarity.EPIC),builder.build());
    }
}
