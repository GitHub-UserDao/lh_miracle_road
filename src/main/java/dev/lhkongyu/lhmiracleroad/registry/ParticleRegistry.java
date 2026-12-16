package dev.lhkongyu.lhmiracleroad.registry;

import com.mojang.serialization.Codec;
import dev.lhkongyu.lhmiracleroad.LHMiracleRoad;
import dev.lhkongyu.lhmiracleroad.client.particle.common.BlastParticleOption;
import dev.lhkongyu.lhmiracleroad.client.particle.common.ElementParticleOption;
import dev.lhkongyu.lhmiracleroad.client.particle.common.GradientParticleOption;
import dev.lhkongyu.lhmiracleroad.client.particle.common.PhotonParticleOption;
import dev.lhkongyu.lhmiracleroad.client.particle.soul.SoulParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ParticleRegistry {

    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES;

    public static final RegistryObject<ParticleType<SoulParticleOption>> SOUL_PARTICLE;
    public static final RegistryObject<ParticleType<SoulParticleOption>> ROTATING_SOUL_PARTICLE;
    public static final RegistryObject<ParticleType<SimpleParticleType>> FIRE_PARTICLE;
    public static final RegistryObject<ParticleType<SimpleParticleType>> COLD_FIRE_PARTICLE;
    public static final RegistryObject<ParticleType<SimpleParticleType>> FIRE_BOTTOM_PARTICLE;
    public static final RegistryObject<SimpleParticleType> BLOCK_FIRE;
    public static final RegistryObject<SimpleParticleType> SAKURA_PETALS;
    public static final RegistryObject<ParticleType<SimpleParticleType>> BLEED;
    public static final RegistryObject<ParticleType<SimpleParticleType>> BLEED_GROUND;
    public static final RegistryObject<ParticleType<PhotonParticleOption>> PHOTON;
    public static final RegistryObject<ParticleType<SimpleParticleType>> LIGHTNING;
    public static final RegistryObject<ParticleType<SimpleParticleType>> POISON;
    public static final RegistryObject<ParticleType<SimpleParticleType>> DARK;
    public static final RegistryObject<ParticleType<SimpleParticleType>> SNOW_FLAKE;
    public static final RegistryObject<ParticleType<BlastParticleOption>> BLAST_WAVE;
    public static final RegistryObject<ParticleType<ElementParticleOption>> ELEMENT;
    public static final RegistryObject<ParticleType<GradientParticleOption>> CRITICAL_HIT;
    public static final RegistryObject<ParticleType<GradientParticleOption>> SLASH;
    public static final RegistryObject<ParticleType<GradientParticleOption>> DIAGONAL_SLASH;
    public static final RegistryObject<ParticleType<GradientParticleOption>> SAKURA_SLASH;

    public static void register(IEventBus eventBus) {
        PARTICLE_TYPES.register(eventBus);
    }

    static {
        PARTICLE_TYPES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, LHMiracleRoad.MODID);
        SOUL_PARTICLE = PARTICLE_TYPES.register("soul", () -> new net.minecraft.core.particles.ParticleType<>(false, SoulParticleOption.DESERIALIZER) {
            public Codec codec() {
                return SoulParticleOption.CODEC;
            }
        });
        ROTATING_SOUL_PARTICLE = PARTICLE_TYPES.register("rotating_soul", () -> new ParticleType<SoulParticleOption>(false, SoulParticleOption.DESERIALIZER) {
            private final Codec<SoulParticleOption> codec = SoulParticleOption.CODEC.xmap(
                    option -> new SoulParticleOption(this, option.getOwnerId()), option -> option);

            @Override
            public Codec<SoulParticleOption> codec() {
                return this.codec;
            }
        });
        FIRE_PARTICLE = PARTICLE_TYPES.register("fire", () -> new SimpleParticleType(false));
        COLD_FIRE_PARTICLE = PARTICLE_TYPES.register("cold_fire", () -> new SimpleParticleType(false));
        FIRE_BOTTOM_PARTICLE = PARTICLE_TYPES.register("fire_bottom", () -> new SimpleParticleType(false));
        BLOCK_FIRE = PARTICLE_TYPES.register("block_fire", () -> new SimpleParticleType(false));
        BLEED = PARTICLE_TYPES.register("bleed", () -> new SimpleParticleType(false));
        BLEED_GROUND = PARTICLE_TYPES.register("bleed_ground", () -> new SimpleParticleType(false));
        PHOTON = PARTICLE_TYPES.register("photon", () -> new net.minecraft.core.particles.ParticleType<>(false, PhotonParticleOption.DESERIALIZER) {
            public Codec codec() {
                return PhotonParticleOption.CODEC;
            }
        });
        LIGHTNING = PARTICLE_TYPES.register("lightning", () -> new SimpleParticleType(false));
        POISON = PARTICLE_TYPES.register("poison", () -> new SimpleParticleType(false));
        DARK = PARTICLE_TYPES.register("dark", () -> new SimpleParticleType(false));
        SNOW_FLAKE = PARTICLE_TYPES.register("snow", () -> new SimpleParticleType(false));

        BLAST_WAVE = PARTICLE_TYPES.register("blast_wave", () -> new ParticleType<BlastParticleOption>(true, BlastParticleOption.DESERIALIZER) {
            public Codec<BlastParticleOption> codec() {
                return BlastParticleOption.CODEC;
            }
        });

        ELEMENT = PARTICLE_TYPES.register("element", () -> new ParticleType<ElementParticleOption>(true, ElementParticleOption.DESERIALIZER) {
            public Codec<ElementParticleOption> codec() {
                return ElementParticleOption.CODEC;
            }
        });

        CRITICAL_HIT = registerGradientParticle("critical_hit");
        SLASH = registerGradientParticle("slash");
        DIAGONAL_SLASH = registerGradientParticle("diagonal_slash");
        SAKURA_SLASH = registerGradientParticle("sakura_slash");
        SAKURA_PETALS = PARTICLE_TYPES.register("sakura_petals", () -> new SimpleParticleType(false));
    }

    private static RegistryObject<ParticleType<GradientParticleOption>> registerGradientParticle(String name) {
        return PARTICLE_TYPES.register(name, () -> new ParticleType<>(false, GradientParticleOption.DESERIALIZER) {
            private final Codec<GradientParticleOption> codec = GradientParticleOption.codec(this);

            @Override
            public Codec<GradientParticleOption> codec() {
                return codec;
            }
        });
    }
}
