package dev.lhkongyu.lhmiracleroad.items.curio.ring;

import dev.lhkongyu.lhmiracleroad.config.curio.CurioConfig.Stat;
import com.google.common.collect.ImmutableMultimap;
import dev.lhkongyu.lhweaponstrengthen.attributes.LHWeaponStrengthenAttributes;
import dev.lhkongyu.lhmiracleroad.items.curio.RingItem;
import dev.lhkongyu.lhmiracleroad.tool.LHMiracleRoadTool;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;

public class CossetRing {

    public static final double VALUE = .09;

    public static final double LUCK = 2;

    public static RingItem addAttributeModifier(){
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(Attributes.MAX_HEALTH, Stat.COSSET_RING_VALUE.modifier(UUID.fromString("ccb6a9aa-1ed4-1ddf-0f00-3ffca81a0f84"), AttributeModifier.Operation.MULTIPLY_BASE));
        builder.put(LHWeaponStrengthenAttributes.BURDEN, Stat.COSSET_RING_VALUE.modifier(UUID.fromString("81029488-7e04-251a-fceb-08151222fb1f"), AttributeModifier.Operation.MULTIPLY_BASE));
        builder.put(LHWeaponStrengthenAttributes.DAMAGE_ADDITION, Stat.COSSET_RING_VALUE.modifier(UUID.fromString("b53b2766-18dc-fd21-a48f-37317a4d373f"), AttributeModifier.Operation.MULTIPLY_BASE));
        builder.put(LHWeaponStrengthenAttributes.DAMAGE_REDUCTION, Stat.COSSET_RING_VALUE.modifier(UUID.fromString("ee13804d-af33-15ca-e1e7-cb2efdbb0bdf"), AttributeModifier.Operation.MULTIPLY_TOTAL));
        builder.put(Attributes.LUCK, Stat.COSSET_RING_LUCK.modifier(UUID.fromString("a9aa539b-7500-31f1-3fff-e6d53c7e1257"), AttributeModifier.Operation.ADDITION));
        builder.put(Attributes.ATTACK_SPEED, Stat.COSSET_RING_VALUE.modifier(UUID.fromString("07266f03-2624-1dac-fd42-e41b3d4a0be7"), AttributeModifier.Operation.MULTIPLY_BASE));

        if (LHMiracleRoadTool.isModExist("irons_spellbooks") || LHMiracleRoadTool.isModExist("epicfight")) {
            Map<UUID,String> attributeNameMap = new LinkedHashMap<>();
            attributeNameMap.put(UUID.fromString("43299b68-d3fc-fde0-0ab5-9e16dd83ef63"),"irons_spellbooks:max_mana");
            attributeNameMap.put(UUID.fromString("d7819143-2685-93da-5828-d1d46a8c8f99"),"irons_spellbooks:mana_regen");
            attributeNameMap.put(UUID.fromString("880be39e-80d5-9010-11e7-d65ab9ead990"),"irons_spellbooks:cooldown_reduction");
            attributeNameMap.put(UUID.fromString("3183ddb2-efde-60c9-5577-d104342bac44"),"epicfight:staminar");

            for (UUID key : attributeNameMap.keySet()) {
                String attributeName = attributeNameMap.get(key);
                ResourceLocation resourceLocation = ForgeRegistries.ATTRIBUTES.getKeys()
                        .stream()
                        .filter(p -> attributeName.equals(p.toString()))
                        .findFirst()
                        .orElse(null);
                Attribute instanceAttribute = ForgeRegistries.ATTRIBUTES.getValue(resourceLocation);
                if (instanceAttribute != null) {
                    builder.put(instanceAttribute, Stat.COSSET_RING_VALUE.modifier(key, AttributeModifier.Operation.MULTIPLY_BASE));
                }
            }
        }

        return new RingItem(new Item.Properties().rarity(Rarity.UNCOMMON),builder.build());
    }
}
