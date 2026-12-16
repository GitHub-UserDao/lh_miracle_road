package dev.lhkongyu.lhmiracleroad.event.client;

import dev.lhkongyu.lhmiracleroad.LHMiracleRoad;
import dev.lhkongyu.lhmiracleroad.abnormal.AbnormalBarRenderer;
import dev.lhkongyu.lhmiracleroad.abnormal.PlayerAbnormalHud;
import dev.lhkongyu.lhmiracleroad.client.particle.bleed.BleedGroundParticle;
import dev.lhkongyu.lhmiracleroad.client.particle.bleed.BleedParticle;
import dev.lhkongyu.lhmiracleroad.client.particle.common.BlastWaveParticle;
import dev.lhkongyu.lhmiracleroad.client.particle.common.ElementParticle;
import dev.lhkongyu.lhmiracleroad.client.particle.common.GradientParticle;
import dev.lhkongyu.lhmiracleroad.client.particle.common.PhotonParticle;
import dev.lhkongyu.lhmiracleroad.client.particle.common.SlashParticle;
import dev.lhkongyu.lhmiracleroad.client.particle.dark.DarkParticle;
import dev.lhkongyu.lhmiracleroad.client.particle.fire.ColdFireParticle;
import dev.lhkongyu.lhmiracleroad.client.particle.fire.FireBottomParticle;
import dev.lhkongyu.lhmiracleroad.client.particle.fire.FireParticle;
import dev.lhkongyu.lhmiracleroad.client.particle.ice.SnowFlakeParticle;
import dev.lhkongyu.lhmiracleroad.client.particle.lightning.LightningParticle;
import dev.lhkongyu.lhmiracleroad.client.particle.poison.PoisonParticle;
import dev.lhkongyu.lhmiracleroad.entity.renderer.HammerSlamRenderer;
import dev.lhkongyu.lhmiracleroad.entity.renderer.HolyStrikeRenderer;
import dev.lhkongyu.lhmiracleroad.entity.renderer.LightningBoltRenderer;
import dev.lhkongyu.lhmiracleroad.entity.renderer.PlayerSoulRenderer;
import dev.lhkongyu.lhmiracleroad.client.particle.soul.RotatingSoulParticle;
import dev.lhkongyu.lhmiracleroad.client.particle.soul.SoulParticle;
import dev.lhkongyu.lhmiracleroad.registry.EntityRegistry;
import dev.lhkongyu.lhmiracleroad.registry.ItemsRegistry;
import dev.lhkongyu.lhmiracleroad.registry.ParticleRegistry;
import dev.lhkongyu.lhmiracleroad.client.screen.overlay.SoulHudOverlay;
import dev.lhkongyu.lhmiracleroad.items.trophy.TrophyDecorator;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterItemDecorationsEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = LHMiracleRoad.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class RegistryEvent {

    /**
     * 粒子注册
     * @param event
     */
    @SubscribeEvent
    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ParticleRegistry.SOUL_PARTICLE.get(), SoulParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.ROTATING_SOUL_PARTICLE.get(), RotatingSoulParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.FIRE_PARTICLE.get(), FireParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.COLD_FIRE_PARTICLE.get(), ColdFireParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.FIRE_BOTTOM_PARTICLE.get(), FireBottomParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.BLOCK_FIRE.get(), FireParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.BLEED.get(), BleedParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.BLEED_GROUND.get(), BleedGroundParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.PHOTON.get(), PhotonParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.LIGHTNING.get(), LightningParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.POISON.get(), PoisonParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.DARK.get(), DarkParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.SNOW_FLAKE.get(), SnowFlakeParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.BLAST_WAVE.get(), BlastWaveParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.ELEMENT.get(), ElementParticle.Provider::new);
        event.registerSpriteSet(ParticleRegistry.CRITICAL_HIT.get(), sprites -> new GradientParticle.Provider(sprites, 8));
        event.registerSpriteSet(ParticleRegistry.SLASH.get(), sprites -> new SlashParticle.Provider(sprites, 4));
        event.registerSpriteSet(ParticleRegistry.DIAGONAL_SLASH.get(), sprites -> new SlashParticle.Provider(sprites, 8));
        event.registerSpriteSet(ParticleRegistry.SAKURA_SLASH.get(), sprites -> new SlashParticle.Provider(sprites, 4, true));
        event.registerSpecial(ParticleRegistry.SAKURA_PETALS.get(), (option, level, x, y, z, dx, dy, dz) -> {
            SlashParticle.spawnPetals(level, x, y, z);
            return null;
        });
    }

    /**
     * 实体注册
     * @param event
     */
    @SubscribeEvent
    public static void rendererRegister(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(EntityRegistry.PLAYER_SOUL.get(), (context) -> new PlayerSoulRenderer(context, 1f));

        event.registerEntityRenderer(EntityRegistry.LIGHTNING_BOLT.get(), LightningBoltRenderer::new);
        event.registerEntityRenderer(EntityRegistry.HOLY_STRIKE.get(), HolyStrikeRenderer::new);
        event.registerEntityRenderer(EntityRegistry.HAMMER_SLAM.get(), HammerSlamRenderer::new);
    }

    /**
     * 实体模型注册
     * @param event
     */
    @SubscribeEvent
    public static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(PlayerSoulRenderer.MODEL_LAYER_LOCATION, PlayerSoulRenderer::createBodyLayer);
    }

    @SubscribeEvent
    public static void registerGuiOverlays(RegisterGuiOverlaysEvent event) {
        // 在这里注册到右下角（HUD 之上）
        event.registerAboveAll("soul_hud", new SoulHudOverlay());
        event.registerAboveAll("abnormal_player", new PlayerAbnormalHud());
        event.registerAboveAll("abnormal_target", new AbnormalBarRenderer());
    }

    @SubscribeEvent
    public static void registerItemDecorations(RegisterItemDecorationsEvent event) {

        TrophyDecorator decorator = new TrophyDecorator();

        event.register(ItemsRegistry.COMMON_TROPHY.get(), decorator);
        event.register(ItemsRegistry.EXQUISITE_TROPHY.get(), decorator);
        event.register(ItemsRegistry.RARE_TROPHY.get(), decorator);
        event.register(ItemsRegistry.EPIC_TROPHY.get(), decorator);
        event.register(ItemsRegistry.LEGEND_TROPHY.get(), decorator);
    }
}
