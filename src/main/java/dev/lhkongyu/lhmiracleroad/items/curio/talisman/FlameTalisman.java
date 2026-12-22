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

public class FlameTalisman {

    public static final double ABNORMAL_BUILDUP = .6;

    public static final double ABNORMAL_DAMAGE = .2;

    public static TalismanItem addAttributeModifier(){
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(LHWeaponStrengthenAttributes.ABNORMAL_BURN_BUILDUP, Stat.FLAME_TALISMAN_ABNORMAL_BUILDUP.modifier(UUID.fromString("4bcfac66-bb9b-420b-9628-44bb606c0ac9"), AttributeModifier.Operation.MULTIPLY_BASE));
        builder.put(LHWeaponStrengthenAttributes.ABNORMAL_BURN_DAMAGE, Stat.FLAME_TALISMAN_ABNORMAL_DAMAGE.modifier(UUID.fromString("9a52ab78-8305-4fed-9c27-2c3521321828"), AttributeModifier.Operation.MULTIPLY_BASE));
        return new TalismanItem(new Item.Properties().rarity(Rarity.EPIC),builder.build());
    }
}
