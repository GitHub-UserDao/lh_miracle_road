package dev.lhkongyu.lhmiracleroad.registry;

import dev.lhkongyu.lhmiracleroad.abnormal.BlackFlameDamageSource;
import dev.lhkongyu.lhmiracleroad.compat.IronsSpellbooksCompat;
import dev.lhkongyu.lhmiracleroad.generator.SpellDamageTypeTagGenerator;
import dev.lhkongyu.lhmiracleroad.generator.SpellDamageTypes;
import dev.lhkongyu.lhmiracleroad.tool.NameTool;
import net.minecraft.Util;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class GemVisualRegistry {
    private static final long BLACK_FLAME_CYCLE_MILLIS = 2400;
    public static final Map<String, Integer> EXTRA_COLORS = new ConcurrentHashMap<>();
    private static final Map<String, ParticleOptions> EXTRA_TRAIL_PARTICLES = new ConcurrentHashMap<>();

    private GemVisualRegistry() {}

    public static void register(String gem, int argb) {
        register(gem, argb, null);
    }

    /**
     * 注册 描边以及拖尾的 argb颜色和拖尾粒子
     */
    public static void register(String gem, int argb, ParticleOptions trailParticle) {
        if (gem == null || gem.isBlank()) throw new IllegalArgumentException("Gem ID must not be blank");
        if (argb == 0) throw new IllegalArgumentException("ARGB 0 is reserved for no outline");
        if (getColor(gem) == 0) EXTRA_COLORS.putIfAbsent(gem, argb);
        if (trailParticle != null && Integer.valueOf(argb).equals(EXTRA_COLORS.get(gem))) {
            EXTRA_TRAIL_PARTICLES.putIfAbsent(gem, trailParticle);
        }
    }

    public static int getColor(String gem) {
        if (gem == null) return 0;
        return switch (gem) {
            case NameTool.FLAME -> rgb(0xFF5D1D);
            case NameTool.BLACK_FLAME -> rgb(0x888888);
            case NameTool.SAKURA -> rgb(0xFF9FC7);
            case NameTool.LIGHTNING -> rgb(0xFF8A1D);
            case NameTool.DARK -> rgb(0xB000FF);
            case NameTool.BLOOD -> rgb(0xFF0000);
            case NameTool.POISON -> rgb(0x00FF00);
            case NameTool.ICE -> rgb(0x7FD5FF);
            case NameTool.SHARP, NameTool.HEAVY -> rgb(0x8A8A8A);
            case NameTool.SOUL -> rgb(0xDBD9BF);
            case NameTool.HOLY -> rgb(0xFFFF80);
            case NameTool.REPAIR_LIGHT -> rgb(0xACE9CA);
            default -> EXTRA_COLORS.getOrDefault(gem, 0);
        };
    }

    public static int getRenderColor(String gem, long millis) {
        if (!NameTool.BLACK_FLAME.equals(gem)) return getColor(gem);

        float phase = (float) Math.floorMod(millis, BLACK_FLAME_CYCLE_MILLIS) / BLACK_FLAME_CYCLE_MILLIS;
        float light = 0.5F - 0.5F * Mth.cos(phase * Mth.TWO_PI);
        int gray = Math.round(Mth.lerp(light, 18.0F, 136.0F));
        return rgb(gray << 16 | gray << 8 | gray);
    }

    public static ParticleOptions getTrailParticle(String gem, ParticleOptions fallback) {
        return gem == null ? fallback : EXTRA_TRAIL_PARTICLES.getOrDefault(gem, fallback);
    }

    public static int getMagicDamageColor(DamageSource source) {
        if (source instanceof BlackFlameDamageSource) return getRenderColor(NameTool.BLACK_FLAME, Util.getMillis());
        if (source.is(SpellDamageTypes.FLAME_MAGIC) || source.is(SpellDamageTypeTagGenerator.FLAME_MAGIC)) {
            return getColor(NameTool.FLAME);
        }
        if (source.is(SpellDamageTypes.LIGHTNING_MAGIC) || source.is(SpellDamageTypeTagGenerator.LIGHTNING_MAGIC)) {
            return getColor(NameTool.LIGHTNING);
        }
        if (source.is(SpellDamageTypes.DARK_MAGIC) || source.is(SpellDamageTypeTagGenerator.DARK_MAGIC)) {
            return getColor(NameTool.DARK);
        }
        if (source.is(SpellDamageTypes.HOLY_MAGIC) || source.is(SpellDamageTypeTagGenerator.HOLY_MAGIC)) {
            return getColor(NameTool.HOLY);
        }
        if (source.is(SpellDamageTypes.SOUL_MAGIC) || source.is(SpellDamageTypeTagGenerator.SOUL_MAGIC)) {
            return getColor(NameTool.SOUL);
        }

        String spellGem = IronsSpellbooksCompat.getDamageGem(source);
        if (spellGem != null) return getColor(spellGem);
        if (source.is(DamageTypeTags.IS_FIRE)) return getColor(NameTool.FLAME);
        if (source.is(DamageTypes.FREEZE) || source.is(DamageTypeTags.IS_FREEZING)) return getColor(NameTool.ICE);
        if (source.is(DamageTypes.LIGHTNING_BOLT) || source.is(DamageTypeTags.IS_LIGHTNING)) return getColor(NameTool.LIGHTNING);
        return 0;
    }

    private static int rgb(int rgb) {
        return 0xFF000000 | rgb;
    }
}
