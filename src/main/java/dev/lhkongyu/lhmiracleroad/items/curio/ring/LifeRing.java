package dev.lhkongyu.lhmiracleroad.items.curio.ring;

import dev.lhkongyu.lhmiracleroad.config.curio.CurioConfig.Stat;
import com.google.common.collect.ImmutableMultimap;
import dev.lhkongyu.lhmiracleroad.items.curio.RingItem;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

import java.util.UUID;

/**
 * 生命戒指 的饰品功能f
 */
public class LifeRing {

    public static final double MAX_HEALTH = .2;

    public static RingItem addAttributeModifier(){
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(Attributes.MAX_HEALTH, Stat.LIFE_RING_MAX_HEALTH.modifier(UUID.fromString("e8e52ef2-a768-b716-ac00-6e77077b1f8a"), AttributeModifier.Operation.MULTIPLY_BASE));
        return new RingItem(new Item.Properties().rarity(Rarity.RARE),builder.build());
    }

    public static void hpSynchronous(Player player){
        player.setHealth((float) player.getAttribute(Attributes.MAX_HEALTH).getValue());
    }
}
