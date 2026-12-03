package dev.lhkongyu.lhmiracleroad.renderType;

import dev.lhkongyu.lhmiracleroad.registry.GemVisualRegistry;
import dev.lhkongyu.lhmiracleroad.tool.GemTool;
import net.minecraft.world.item.ItemStack;

public final class ItemOutlineColor {

    private ItemOutlineColor() {
    }

    public static int[] getColors(ItemStack stack) {
        int color = getColor(GemTool.getInfusion(stack));
        return color == 0 ? new int[0] : new int[]{color};
    }

    public static int getColor(String gem) {
        return GemVisualRegistry.getColor(gem);
    }

    public static boolean hasOutline(int[] argbColors) {
        return argbColors.length > 0;
    }
}
