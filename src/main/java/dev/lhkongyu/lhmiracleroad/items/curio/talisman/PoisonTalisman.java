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

public class PoisonTalisman {

    public static final double ABNORMAL_BUILDUP = .6;

    public static final double ABNORMAL_DAMAGE = .2;

    public static TalismanItem addAttributeModifier(){
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(LHWeaponStrengthenAttributes.ABNORMAL_POISON_BUILDUP, Stat.POISON_TALISMAN_ABNORMAL_BUILDUP.modifier(UUID.fromString("47d1ca79-1897-48da-ae35-f24e3d65e203"), AttributeModifier.Operation.MULTIPLY_BASE));
        builder.put(LHWeaponStrengthenAttributes.ABNORMAL_POISON_DAMAGE, Stat.POISON_TALISMAN_ABNORMAL_DAMAGE.modifier(UUID.fromString("ef8bb92e-591d-471b-9470-c2d45e6663b4"), AttributeModifier.Operation.MULTIPLY_BASE));
        return new TalismanItem(new Item.Properties().rarity(Rarity.EPIC),builder.build());
    }
}
