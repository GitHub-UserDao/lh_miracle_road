package dev.lhkongyu.lhmiracleroad.abnormal;

import dev.lhkongyu.lhmiracleroad.abnormal.capability.AbnormalProvider;
import dev.lhkongyu.lhmiracleroad.items.dust.DustInfusion;
import dev.lhkongyu.lhmiracleroad.attributes.AttributeInstanceAccess;
import dev.lhkongyu.lhmiracleroad.attributes.LHMiracleRoadAttributes;
import dev.lhkongyu.lhmiracleroad.client.particle.common.PhotonParticleOption;
import dev.lhkongyu.lhmiracleroad.generator.SpellDamageTypes;
import dev.lhkongyu.lhmiracleroad.registry.ParticleRegistry;
import dev.lhkongyu.lhmiracleroad.tool.NameTool;
import dev.lhkongyu.lhmiracleroad.tool.LHMiracleRoadTool;
import dev.lhkongyu.lhmiracleroad.tool.SyncTool;
import dev.lhkongyu.lhmiracleroad.tool.particle.ParticleTool;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import org.joml.Vector3f;

public class AbnormalTool {
    private static final ThreadLocal<NonImpactHit> NON_IMPACT_HIT = new ThreadLocal<>();

    private record NonImpactHit(LivingEntity target, DamageSource source) {}

    public static int getMaxBuildup(float hp, float armor){
        int node = 20;

        if (hp <= 20) return applyArmor(80, armor);

        int buildup = 80;
        if (hp > 30) buildup += 40;
        if (hp > 50) buildup += 35;

        int stages = Math.max(0, (int)((hp - 60) / node));
        for (int i = 0; i < stages; i++) {
            buildup += Math.max(3, (node + 15) - ((i + 1) * 2));
        }
        return applyArmor(buildup, armor);
    }

    public static int getBurnMaxBuildup(float hp){
        int node = 20;

        if (hp <= 20) return 14;

        int buildup = 14;
        int stages = Math.max(0, (int)((hp - 20) / node));
        for (int i = 0; i < stages; i++) {
            buildup += Math.max(2, (node - 6) - ((i + 1) * 2));
        }
        return buildup;
    }

    private static int applyArmor(int buildup, float armor) {
        return Math.round(buildup * (1F + armor * 0.015F));
    }

    public static float abnormalBuildupRaise(float damage,LivingEntity source){
        if (source instanceof Player player) {
            AttributeInstance abnormalAttributeInstance = player.getAttribute(LHMiracleRoadAttributes.ABNORMAL_BUILDUP);
            if (abnormalAttributeInstance != null) {
                damage = (float) (damage * abnormalAttributeInstance.getValue());
            }
        }

        return damage;
    }

    public static void setAbnormalBuildup(AbnormalType abnormalType,float abnormalValue,int maxBuildup,LivingEntity target,LivingEntity source){
        target.getCapability(AbnormalProvider.CAPABILITY).ifPresent(cap -> {
            boolean triggered = cap.addBuildUp(source, target, abnormalType, abnormalValue, maxBuildup);
            SyncTool.abnormalSync(target, triggered ? abnormalType : null);
        });
    }

    public static void applyBlackFlame(LivingEntity target, LivingEntity source) {
        target.getCapability(AbnormalProvider.CAPABILITY).ifPresent(cap -> {
            boolean started = cap.applyBlackFlame(source, target);
            SyncTool.abnormalSync(target, started ? AbnormalType.BLACK_FLAME : null);
        });
    }

    public static boolean hurtWithoutImpact(LivingEntity target, DamageSource source, float damage) {
        NonImpactHit previous = NON_IMPACT_HIT.get();
        float health = target.getHealth();
        float absorption = target.getAbsorptionAmount();
        int hurtTime = target.hurtTime;
        int hurtDuration = target.hurtDuration;
        NON_IMPACT_HIT.set(new NonImpactHit(target, source));
        boolean accepted;
        try {
            accepted = LHMiracleRoadTool.hurtPreservingCooldown(target, source, damage);
        } finally {
            target.hurtTime = hurtTime;
            target.hurtDuration = hurtDuration;
            if (previous == null) NON_IMPACT_HIT.remove();
            else NON_IMPACT_HIT.set(previous);
        }
        // The in-hurt broadcast is deferred until we know the pulse actually removed health.
        if (accepted && (target.getHealth() < health || target.getAbsorptionAmount() < absorption)) {
            target.level().broadcastDamageEvent(target, source);
        }
        return accepted;
    }

    public static boolean isApplyingNonImpactDamage(LivingEntity target) {
        NonImpactHit hit = NON_IMPACT_HIT.get();
        return hit != null && hit.target() == target;
    }

    public static boolean isApplyingNonImpactDamage(Entity target, DamageSource source) {
        NonImpactHit hit = NON_IMPACT_HIT.get();
        return hit != null && hit.target() == target && hit.source() == source;
    }

    public static void attackAbnormalBuildup(LivingEntity target,LivingEntity source, DustInfusion.Type dust) {
        float bleed = (float) DustInfusion.attackAttribute(source, LHMiracleRoadAttributes.ABNORMAL_BLEED_BUILDUP, dust);
        float frost = (float) DustInfusion.attackAttribute(source, LHMiracleRoadAttributes.ABNORMAL_FROST_BUILDUP, dust);
        float poison = (float) DustInfusion.attackAttribute(source, LHMiracleRoadAttributes.ABNORMAL_POISON_BUILDUP, dust);
        float sakura = (float) DustInfusion.attackAttribute(source, LHMiracleRoadAttributes.ABNORMAL_SAKURA_SLASH_BUILDUP, dust);

        int maxBuildup;
        if (bleed > 0){
            bleed = abnormalBuildupRaise(bleed,source);
            maxBuildup = AbnormalTool.getMaxBuildup(target.getMaxHealth(),target.getArmorValue());
            setAbnormalBuildup(AbnormalType.BLEED,bleed,maxBuildup,target,source);
        }
        if (frost > 0){
            frost = abnormalBuildupRaise(frost,source);
            maxBuildup = AbnormalTool.getMaxBuildup(target.getMaxHealth(),target.getArmorValue());
            setAbnormalBuildup(AbnormalType.FROST,frost,maxBuildup,target,source);
        }

        if (poison > 0){
            poison = abnormalBuildupRaise(poison,source);
            maxBuildup = AbnormalTool.getMaxBuildup(target.getMaxHealth(),target.getArmorValue());
            setAbnormalBuildup(AbnormalType.POISON,poison,maxBuildup,target,source);
        }
        if (sakura > 0 && Float.isFinite(sakura) && target.isAlive()) {
            setAbnormalBuildup(AbnormalType.SAKURA_SLASH, abnormalBuildupRaise(sakura, source),
                    getMaxBuildup(target.getMaxHealth(), target.getArmorValue()), target, source);
        }
    }

    public static void attackAbnormalBurnBuildup(LivingEntity target,LivingEntity source,float amount) {
        if (amount > 0){
            if (source instanceof Player player) {
                AttributeInstance abnormalBurnAttributeInstance = player.getAttribute(LHMiracleRoadAttributes.ABNORMAL_BURN_BUILDUP);
                if (abnormalBurnAttributeInstance != null) {
                    AttributeInstanceAccess abnormalBurnInstanceAccess = ((AttributeInstanceAccess) abnormalBurnAttributeInstance);
                    float accessDamage = (float) abnormalBurnInstanceAccess.lh_miracle_road$computeIncreasedValueForInitial(1);
                    amount = amount * accessDamage;
                }

                AttributeInstance abnormalAttributeInstance = player.getAttribute(LHMiracleRoadAttributes.ABNORMAL_BUILDUP);
                if (abnormalAttributeInstance != null) {
                    amount = (float) (amount * abnormalAttributeInstance.getValue());
                }
            }
            int maxBuildup = AbnormalTool.getBurnMaxBuildup(target.getMaxHealth());
            setAbnormalBuildup(AbnormalType.BURN,amount,maxBuildup,target,source);
        }
    }

    public static boolean isAbnormalDamageTypes(DamageSource damageSource){
        if (damageSource.is(SpellDamageTypes.ABNORMAL_BLEED)){
            return true;
        }else if (damageSource.is(SpellDamageTypes.ABNORMAL_FROST)){
            return true;
        }else if (damageSource.is(SpellDamageTypes.ABNORMAL_POISON)){
            return true;
        }else return damageSource.is(SpellDamageTypes.ABNORMAL_BURN) || isTimedDamage(damageSource);
    }

    public static boolean isTimedDamage(DamageSource source) {
        return source.is(SpellDamageTypes.ABNORMAL_BLACK_FLAME) || source.is(SpellDamageTypes.ABNORMAL_SAKURA_SLASH);
    }

    private static void abnormalDamage(LivingDamageEvent event, Player player, Attribute attribute, DamageSource damageSource, ResourceKey<DamageType> abnormalType){
        if (damageSource.is(abnormalType)){
            AttributeInstance abnormal = player.getAttribute(attribute);
            if (abnormal != null) {
                float damage = (float) (event.getAmount() * abnormal.getValue());
                event.setAmount(damage);
            }
        }
    }

    public static void setAbnormalDamage(LivingDamageEvent event, Player player){
        DamageSource damageSource = event.getSource();
        //异常伤害加成
        if (AbnormalTool.isAbnormalDamageTypes(damageSource)){
            //单独异常伤害加成
            abnormalDamage(event,player,LHMiracleRoadAttributes.ABNORMAL_BLEED_DAMAGE,damageSource,SpellDamageTypes.ABNORMAL_BLEED);
            abnormalDamage(event,player,LHMiracleRoadAttributes.ABNORMAL_FROST_DAMAGE,damageSource,SpellDamageTypes.ABNORMAL_FROST);
            abnormalDamage(event,player,LHMiracleRoadAttributes.ABNORMAL_POISON_DAMAGE,damageSource,SpellDamageTypes.ABNORMAL_POISON);
            abnormalDamage(event,player,LHMiracleRoadAttributes.ABNORMAL_BURN_DAMAGE,damageSource,SpellDamageTypes.ABNORMAL_BURN);

            //全部异常伤害加成
            AttributeInstance abnormalAttributeInstance = player.getAttribute(LHMiracleRoadAttributes.ABNORMAL_DAMAGE);
            if (abnormalAttributeInstance != null) {
                float damage = (float) (event.getAmount() * abnormalAttributeInstance.getValue());
                event.setAmount(damage);
            }
        }
    }

    public static void abnormalAddParticle(LivingEntity target,float damage,String abnormal){
        float width = target.getBbWidth();
        float height = target.getBbHeight();
        Vec3 position = target.position().add(0.0F, (height / 2.0F), 0.0F);
        int particleCount = (int) Math.max(10.0F * width * height + Math.min(damage,30),12);

        switch (abnormal){
            case NameTool.BLOOD:
                ParticleTool.spawnServerParticles(target.level(),
                        (SimpleParticleType) ParticleRegistry.BLEED.get(),
                        true,
                        position.x, position.y, position.z,
                        particleCount,
                        width / 3.0F, height / 8.0F, width / 3.0F,
                        0.1);
                break;
            case NameTool.ICE:
                Vector3f color = ParticleTool.RGBChangeVector3f(203,219,252);
                ParticleTool.spawnServerParticles(target.level(),
                        new PhotonParticleOption(color,1.25f,0),
                        true,
                        position.x, position.y, position.z,
                        particleCount,
                        width / 5.0F, height / 5.0F, width / 5.0F,
                        0.075);
                ParticleTool.spawnServerParticles(target.level(),
                        (SimpleParticleType)ParticleRegistry.SNOW_FLAKE.get(),
                        true,
                        position.x, position.y, position.z,
                        particleCount / 2,
                        width / 5.0F, height / 5.0F, width / 5.0F,
                        0.035);
                break;
        }
    }

    public static void abnormalSustainParticle(LivingEntity target,int particleCount,String abnormal){
        float width = target.getBbWidth();
        float height = target.getBbHeight();
        Vec3 position = target.position().add(0.0F, (height / 2.0F), 0.0F);

        particleCount = (int) Math.min(Math.max(particleCount * width * height,particleCount),30);
        switch (abnormal){
            case NameTool.ICE:
                ParticleTool.spawnServerParticles(target.level(),
                        (SimpleParticleType)ParticleRegistry.SNOW_FLAKE.get(),
                        true,
                        position.x, position.y, position.z,
                        particleCount,
                        width / 5.0F, height / 5.0F, width / 5.0F,
                        0.035);
                break;
            case NameTool.POISON:
                ParticleTool.spawnServerParticles(target.level(),
                        (SimpleParticleType)ParticleRegistry.POISON.get(),
                        true,
                        position.x, position.y, position.z,
                        particleCount,
                        width / 5.0F, height / 5.0F, width / 5.0F,
                        0.03);
                break;
            case NameTool.FLAME:
                ParticleTool.spawnServerParticles(target.level(),
                        (SimpleParticleType)ParticleRegistry.FIRE_PARTICLE.get(),
                        true,
                        position.x, position.y, position.z,
                        particleCount,
                        width / 4.0F, height / 5.0F, width / 4.0F,
                        0.05);
                break;
            case NameTool.BLACK_FLAME:
                ParticleTool.spawnServerParticles(target.level(), ParticleRegistry.BLOCK_FIRE.get(), true,
                        position.x, position.y, position.z, particleCount,
                        width / 4.0F, height / 5.0F, width / 4.0F, 0.05);
        }
    }

}
