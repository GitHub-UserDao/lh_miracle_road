package dev.lhkongyu.lhmiracleroad.registry;

import dev.lhkongyu.lhmiracleroad.abnormal.BlackFlameDamageSource;
import dev.lhkongyu.lhmiracleroad.client.particle.soul.SoulParticleOption;
import dev.lhkongyu.lhmiracleroad.compat.IronsSpellbooksCompat;
import dev.lhkongyu.lhmiracleroad.generator.SpellDamageTypeTagGenerator;
import dev.lhkongyu.lhmiracleroad.generator.SpellDamageTypes;
import dev.lhkongyu.lhmiracleroad.tool.NameTool;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class GemVisualRegistry {
    public static final Map<String, Integer> EXTRA_COLORS = new ConcurrentHashMap<>();
    private static final Map<String, ParticleOptions> EXTRA_TRAIL_PARTICLES = new ConcurrentHashMap<>();
    private static final Map<String, BladePattern> BLADE_PARTICLES = new ConcurrentHashMap<>();
    private static final SoulParticleOption FREE_SOUL = new SoulParticleOption(-1);

    public enum BladeMode { SINGLE, SPARSE, PAIRED, ALTERNATING, SPRAY }

    public record BladePattern(BladeMode mode, Supplier<? extends ParticleOptions> first,
                               Supplier<? extends ParticleOptions> second, int maxSamples, double spacing) {
        public BladePattern {
            if (mode == null || first == null || (mode != BladeMode.SINGLE && mode != BladeMode.SPARSE && second == null)
                    || maxSamples < 1 || !Double.isFinite(spacing) || spacing <= 0) {
                throw new IllegalArgumentException("Invalid blade particle pattern");
            }
        }

        public ParticleOptions particleAt(int index) {
            return mode == BladeMode.ALTERNATING && (index & 1) != 0 ? second.get() : first.get();
        }
    }

    static {
        registerBladeParticle(NameTool.FLAME, () -> ParticleRegistry.BLADE_FIRE.get());
        registerBladeParticle(NameTool.BLACK_FLAME, () -> ParticleRegistry.BLADE_BLOCK_FIRE.get());
        registerBladePattern(NameTool.BLOOD, new BladePattern(BladeMode.SPRAY,
                () -> ParticleRegistry.BLOOD_FLAME.get(), () -> (SimpleParticleType) ParticleRegistry.BLEED.get(), 4, 0.20));
        registerAlternatingBlade(NameTool.ICE, () -> ParticleRegistry.DARK_FROST.get(), () -> ParticleRegistry.FROST.get());
        registerAlternatingBlade(NameTool.HOLY, () -> ParticleRegistry.DARK_HOLY.get(), () -> ParticleRegistry.HOLY.get());
        registerBladePattern(NameTool.LIGHTNING, new BladePattern(BladeMode.SINGLE,
                () -> ParticleRegistry.LIGHTNING_BRANCH.get(), null, 2, 0.36));
        registerAlternatingBlade(NameTool.POISON, () -> ParticleRegistry.POISON_SPEW.get(),
                () -> (SimpleParticleType) ParticleRegistry.POISON.get());
        registerAlternatingBlade(NameTool.SOUL, () -> ParticleRegistry.DARK_SOUL.get(), () -> FREE_SOUL);
        registerBladeParticle(NameTool.DARK, () -> (SimpleParticleType) ParticleRegistry.DARK.get());
        // 每次散花本身会生成三片花瓣。
        registerBladePattern(NameTool.SAKURA, new BladePattern(BladeMode.SPARSE,
                () -> ParticleRegistry.SAKURA_PETALS.get(), null, 2, 0.65));
    }

    /** 刀光单独注册，延迟到生成粒子时再访问 Forge 注册表。 */
    public static void registerBladeParticle(String gem, Supplier<? extends ParticleOptions> particle) {
        registerBladePattern(gem, new BladePattern(BladeMode.SINGLE, particle, null, 6, 0.14));
    }

    public static void registerPairedBlade(String gem, Supplier<? extends ParticleOptions> tip,
                                           Supplier<? extends ParticleOptions> inner) {
        registerBladePattern(gem, new BladePattern(BladeMode.PAIRED, tip, inner, 3, 0.28));
    }

    public static void registerAlternatingBlade(String gem, Supplier<? extends ParticleOptions> first,
                                                Supplier<? extends ParticleOptions> second) {
        registerBladePattern(gem, new BladePattern(BladeMode.ALTERNATING, first, second, 6, 0.14));
    }

    public static void registerBladePattern(String gem, BladePattern pattern) {
        if (gem == null || gem.isBlank()) throw new IllegalArgumentException("Gem ID must not be blank");
        BLADE_PARTICLES.put(gem, pattern);
    }

    public static BladePattern getBladePattern(String gem) {
        return gem == null ? null : BLADE_PARTICLES.get(gem);
    }

    public static ParticleOptions getBladeParticle(String gem) {
        var pattern = getBladePattern(gem);
        return pattern == null ? null : pattern.particleAt(0);
    }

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
            case NameTool.BLACK_FLAME -> rgb(0x303030);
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

    /** @deprecated Use {@link #getColor(String)} for an infusion's display tint. */
    @Deprecated
    public static int getRenderColor(String gem, long millis) {
        return getColor(gem);
    }

    public static ParticleOptions getTrailParticle(String gem, ParticleOptions fallback) {
        return gem == null ? fallback : EXTRA_TRAIL_PARTICLES.getOrDefault(gem, fallback);
    }

    public static int getMagicDamageColor(DamageSource source) {
        if (source instanceof BlackFlameDamageSource) return getColor(NameTool.BLACK_FLAME);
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
