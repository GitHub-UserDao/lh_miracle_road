package dev.lhkongyu.lhmiracleroad.items.curio.ring;

import dev.lhkongyu.lhmiracleroad.config.curio.CurioConfig.Stat;
import com.google.common.collect.ImmutableMultimap;
import dev.lhkongyu.lhweaponstrengthen.attributes.LHWeaponStrengthenAttributes;
import dev.lhkongyu.lhmiracleroad.capability.PlayerCurio;
import dev.lhkongyu.lhmiracleroad.capability.PlayerCurioProvider;
import dev.lhkongyu.lhmiracleroad.items.curio.RingItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

import java.util.Optional;
import java.util.UUID;

public class CatRing {

    public static final double MOVEMENT_SPEED = .3;

    public static final double JUMP = .3;

    public static void equipCatRing(LivingEntity livingEntity, boolean isEquipCatRing){
        livingEntity.getCapability(PlayerCurioProvider.PLAYER_CURIO_PROVIDER).ifPresent(playerCurio -> {
            playerCurio.setEquipCatRing(isEquipCatRing);
        });
    }

    public static RingItem addAttributeModifier(){
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(Attributes.MOVEMENT_SPEED, Stat.CAT_RING_MOVEMENT_SPEED.modifier(UUID.fromString("ff008da9-a580-c426-a561-95bf73fdef45"), AttributeModifier.Operation.MULTIPLY_BASE));
        builder.put(LHWeaponStrengthenAttributes.JUMP, Stat.CAT_RING_JUMP.modifier(UUID.fromString("d3eca14b-7993-bfbb-f12e-e2336d48bf6a"), AttributeModifier.Operation.MULTIPLY_BASE));

        return new RingItem(new Item.Properties().rarity(Rarity.RARE),builder.build());
    }

    public static boolean getIsEquipCatRing(Player player){
        Optional<PlayerCurio> playerCurioOptional = player.getCapability(PlayerCurioProvider.PLAYER_CURIO_PROVIDER).resolve();
        return playerCurioOptional.map(PlayerCurio::isEquipCatRing).orElse(false);
    }
}
