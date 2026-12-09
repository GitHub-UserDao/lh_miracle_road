package dev.lhkongyu.lhmiracleroad.items.dust;

import net.minecraft.world.item.ItemStack;

public final class EnchantingDustItem extends HandAppliedDustItem {
    private final DustInfusion.Type type;

    public EnchantingDustItem(Properties properties, DustInfusion.Type type) {
        super(properties);
        this.type = type;
    }

    @Override
    protected boolean canApply(ItemStack target, long gameTime) {
        return DustInfusion.canApply(target, type, gameTime);
    }

    @Override
    protected void apply(ItemStack target, long gameTime) {
        DustInfusion.apply(target, type, gameTime);
    }

    @Override
    protected String animationColorKey() {
        return type.gem();
    }
}
