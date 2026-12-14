package dev.lhkongyu.lhmiracleroad.tool;

import com.google.gson.JsonElement;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class SoulAmounts {
    private static final BigDecimal MAX = BigDecimal.valueOf(Long.MAX_VALUE);

    private SoulAmounts() {}

    public static long readSaved(CompoundTag tag, String key) {
        if (tag.contains(key, Tag.TAG_INT)) return Integer.toUnsignedLong(tag.getInt(key));
        return Math.max(0L, tag.getLong(key));
    }

    public static long readSynced(JsonElement value) {
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) return 0L;
        try {
            return Math.max(0L, value.getAsBigDecimal().longValueExact());
        } catch (ArithmeticException | NumberFormatException invalid) {
            return 0L;
        }
    }

    public static long scale(long amount, double multiplier, RoundingMode rounding) {
        return BigDecimal.valueOf(amount).multiply(BigDecimal.valueOf(multiplier))
                .setScale(0, rounding).max(BigDecimal.ZERO).min(MAX).longValueExact();
    }
}
