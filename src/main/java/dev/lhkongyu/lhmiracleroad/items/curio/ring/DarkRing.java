package dev.lhkongyu.lhmiracleroad.items.curio.ring;

import dev.lhkongyu.lhmiracleroad.config.curio.CurioConfig.Stat;
import com.google.common.collect.ImmutableMultimap;
import dev.lhkongyu.lhweaponstrengthen.attributes.LHWeaponStrengthenAttributes;
import dev.lhkongyu.lhmiracleroad.items.curio.RingItem;
import dev.lhkongyu.lhmiracleroad.tool.LHMiracleRoadTool;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.UUID;

public class DarkRing {

    public static final double MAGIC_DAMAGE_ADDITION = .26;

    public static final double DAMAGE_REDUCTION = -.08;

    public static RingItem addAttributeModifier(){
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(LHWeaponStrengthenAttributes.DARK_ATTRIBUTE_DAMAGE, Stat.DARK_RING_MAGIC_DAMAGE_ADDITION.modifier(UUID.fromString("f5a2d7f6-ee9e-429f-9fac-ef571c1df73b"), AttributeModifier.Operation.MULTIPLY_BASE));
        builder.put(LHWeaponStrengthenAttributes.DAMAGE_REDUCTION, Stat.DARK_RING_DAMAGE_REDUCTION.modifier(UUID.fromString("c0ed3032-9ee0-4a0f-9b88-34fb5e8fd20c"), AttributeModifier.Operation.MULTIPLY_TOTAL));
        if (LHMiracleRoadTool.isModExist("irons_spellbooks")) {
            String attributeName = "irons_spellbooks:ender_spell_power";
            ResourceLocation resourceLocation = ForgeRegistries.ATTRIBUTES.getKeys()
                    .stream()
                    .filter(p -> attributeName.equals(p.toString()))
                    .findFirst()
                    .orElse(null);

            Attribute instanceAttribute = ForgeRegistries.ATTRIBUTES.getValue(resourceLocation);
            if (instanceAttribute != null) {
                builder.put(instanceAttribute, Stat.DARK_RING_MAGIC_DAMAGE_ADDITION.modifier(UUID.fromString("b971c68a-6722-46e7-bd63-d2afe295486a"), AttributeModifier.Operation.MULTIPLY_BASE));
            }
        }
        return new RingItem(new Item.Properties().rarity(Rarity.EPIC),builder.build());
    }
}
