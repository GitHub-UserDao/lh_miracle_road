package dev.lhkongyu.lhmiracleroad.renderType;

import dev.lhkongyu.lhmiracleroad.tool.NameTool;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

public final class ItemOutlineColor {

    private ItemOutlineColor() {
    }

    public static int[] getColors(ItemStack stack) {
        if (stack.isEmpty() || stack.getTag() == null) {
            return new int[0];
        }

        CompoundTag gemTag = stack.getTag().getCompound("lh_gem");
        if (!gemTag.contains("type")) {
            return new int[0];
        }

        int color = getColor(gemTag.getString("type"));
        return color == 0 ? new int[0] : new int[]{color};
    }

    public static int getColor(String gem) {
        return switch (gem) {
            case NameTool.FLAME -> rgb(0xFF5D1D);
            case NameTool.LIGHTNING -> rgb(0xFF8A1D);
            case NameTool.DARK -> rgb(0xB000FF);
            case NameTool.BLOOD -> rgb(0xFF0000);
            case NameTool.POISON -> rgb(0x00FF00);
            case NameTool.ICE -> rgb(0x7FD5FF);
            case NameTool.SHARP, NameTool.HEAVY -> rgb(0x8A8A8A);
            case NameTool.SOUL -> rgb(0xDBD9BF);
            case NameTool.HOLY -> rgb(0xFFFF80);
            default -> 0;
        };
    }

    private static int rgb(int rgb) {
        return 0xFF000000 | rgb;
    }

    public static boolean hasOutline(int[] argbColors) {
        return argbColors.length > 0;
    }
}
