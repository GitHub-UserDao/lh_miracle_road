package dev.lhkongyu.lhmiracleroad.renderType;

import dev.lhkongyu.lhmiracleroad.registry.GemVisualRegistry;
import dev.lhkongyu.lhmiracleroad.tool.GemTool;
import net.minecraft.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

public final class ItemOutlineColor {

    private ItemOutlineColor() {
    }

    public static int[] getColors(ItemStack stack, @Nullable Level level) {
        String infusion = level == null ? GemTool.getInfusion(stack) : GemTool.getVisualInfusion(stack, level.getGameTime());
        int color = GemVisualRegistry.getRenderColor(infusion, Util.getMillis());
        return color == 0 ? new int[0] : new int[]{color};
    }

    public static int getColor(String gem) {
        return GemVisualRegistry.getColor(gem);
    }

    public static boolean hasOutline(int[] argbColors) {
        return argbColors.length > 0;
    }
}
