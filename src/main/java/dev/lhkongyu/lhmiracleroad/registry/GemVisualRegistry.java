package dev.lhkongyu.lhmiracleroad.registry;

import dev.lhkongyu.lhmiracleroad.tool.NameTool;
import net.minecraft.core.particles.ParticleOptions;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class GemVisualRegistry {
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
            case NameTool.LIGHTNING -> rgb(0xFF8A1D);
            case NameTool.DARK -> rgb(0xB000FF);
            case NameTool.BLOOD -> rgb(0xFF0000);
            case NameTool.POISON -> rgb(0x00FF00);
            case NameTool.ICE -> rgb(0x7FD5FF);
            case NameTool.SHARP, NameTool.HEAVY -> rgb(0x8A8A8A);
            case NameTool.SOUL -> rgb(0xDBD9BF);
            case NameTool.HOLY -> rgb(0xFFFF80);
            default -> EXTRA_COLORS.getOrDefault(gem, 0);
        };
    }

    public static ParticleOptions getTrailParticle(String gem, ParticleOptions fallback) {
        return gem == null ? fallback : EXTRA_TRAIL_PARTICLES.getOrDefault(gem, fallback);
    }

    private static int rgb(int rgb) {
        return 0xFF000000 | rgb;
    }
}
