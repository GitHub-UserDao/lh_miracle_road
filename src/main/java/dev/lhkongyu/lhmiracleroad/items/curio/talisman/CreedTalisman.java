package dev.lhkongyu.lhmiracleroad.items.curio.talisman;

import dev.lhkongyu.lhmiracleroad.items.curio.CreedTalismanItem;
import dev.lhkongyu.lhmiracleroad.items.curio.TalismanItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

public class CreedTalisman {

    public static TalismanItem createCreedTalisman(){

        return new CreedTalismanItem(new Item.Properties().rarity(Rarity.RARE),null);
    }
}
