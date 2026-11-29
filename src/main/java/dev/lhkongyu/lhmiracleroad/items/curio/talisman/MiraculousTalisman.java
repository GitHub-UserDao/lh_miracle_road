package dev.lhkongyu.lhmiracleroad.items.curio.talisman;

import dev.lhkongyu.lhmiracleroad.items.curio.MiraculousTalismanItem;
import dev.lhkongyu.lhmiracleroad.items.curio.TalismanItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

public class MiraculousTalisman {

    public static TalismanItem createCreedTalisman(){

        return new MiraculousTalismanItem(new Item.Properties().rarity(Rarity.UNCOMMON),null);
    }
}
