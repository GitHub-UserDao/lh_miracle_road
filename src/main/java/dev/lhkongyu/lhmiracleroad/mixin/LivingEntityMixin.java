package dev.lhkongyu.lhmiracleroad.mixin;


import dev.lhkongyu.lhmiracleroad.attributes.AttributeInstanceAccess;
import dev.lhkongyu.lhmiracleroad.items.dust.DustInfusion;
import dev.lhkongyu.lhmiracleroad.data.loot.MobWeaponBinding;
import dev.lhkongyu.lhmiracleroad.abnormal.AbnormalTool;
import dev.lhkongyu.lhmiracleroad.attributes.LHMiracleRoadAttributes;
import dev.lhkongyu.lhmiracleroad.capability.PlayerOccupationAttributeProvider;
import dev.lhkongyu.lhmiracleroad.config.LHMiracleRoadConfig;
import dev.lhkongyu.lhmiracleroad.items.curio.ring.RadianceRing;
import dev.lhkongyu.lhmiracleroad.items.curio.ring.CatRing;
import dev.lhkongyu.lhmiracleroad.tool.LHMiracleRoadTool;
import dev.lhkongyu.lhmiracleroad.tool.SyncTool;
import dev.lhkongyu.lhmiracleroad.tool.particle.ParticleTool;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.List;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    // Mob.setItemSlot 在这里传入实际被替换的物品堆，装备变更事件中拿到的只是快照。
    @Inject(method = "onEquipItem", at = @At("TAIL"))
    private void lhmiracleroad$releaseSpawnWeapon(EquipmentSlot slot, ItemStack previous, ItemStack equipped,
                                                  CallbackInfo ci) {
        if (slot.getType() != EquipmentSlot.Type.HAND || previous == equipped) return;
        LivingEntity entity = (LivingEntity) (Object) this;
        if (!(entity instanceof Mob) || entity.level().isClientSide) return;
        MobWeaponBinding.release(previous);
        MobWeaponBinding.checkHand(entity, equipped);
    }

	@Shadow @Nullable public abstract AttributeInstance getAttribute(Attribute p_21052_);

	@Shadow public abstract Collection<MobEffectInstance> getActiveEffects();

	@Shadow public int hurtTime;
	@Shadow public int hurtDuration;

	@Unique
	private static final ThreadLocal<DamageSource> CURRENT_SOURCE = new ThreadLocal<>();

	@Unique
	private int entityDroppedXp = 0;

	@Inject(method = "handleDamageEvent", at = @At("HEAD"), cancellable = true)
	private void lhmiracleroad$flashTimedDamage(DamageSource source, CallbackInfo callback) {
		if (!AbnormalTool.isTimedDamage(source)) return;
		if (this.hurtTime <= 0) {
			this.hurtDuration = 2;
			this.hurtTime = this.hurtDuration;
		}
		callback.cancel();
	}

	@Redirect(method = "hurt", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/Level;broadcastDamageEvent(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;)V"))
	private void lhmiracleroad$deferNonImpactFeedback(Level level, Entity target, DamageSource source) {
		if (!AbnormalTool.isApplyingNonImpactDamage(target, source)) level.broadcastDamageEvent(target, source);
	}

	@Inject(method = "playHurtSound", at = @At("HEAD"), cancellable = true)
	private void lhmiracleroad$skipTimedDamageSound(DamageSource source, CallbackInfo callback) {
		if (AbnormalTool.isTimedDamage(source)) callback.cancel();
	}

	@Redirect(method = "hurt", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;indicateDamage(DD)V"))
	private void lhmiracleroad$skipTimedDamageTilt(LivingEntity target, double x, double z) {
		if (!AbnormalTool.isApplyingNonImpactDamage(target)) target.indicateDamage(x, z);
	}

	@ModifyVariable(method = "hurt", at = @At("HEAD"), ordinal = 0, argsOnly = true)
	private float lh_miracle_road$modifyVariableAtDamage(float damage, DamageSource source) {
		if (damage < 0) {
			return damage;
		}

		if (source.getEntity() instanceof Player player) {
			if (source.is(DamageTypeTags.IS_PROJECTILE)) {
				var attribute = ((AttributeInstanceAccess) player.getAttribute(LHMiracleRoadAttributes.RANGED_DAMAGE));
                if (attribute != null) {
                    damage = (float) attribute.lh_miracle_road$computeIncreasedValueForInitial(damage,
                            DustInfusion.rangedAdjustment(player, source.getDirectEntity()));
                }
            }
		}
		return damage;
	}

	@ModifyVariable(method = "heal", at = @At("HEAD"), ordinal = 0, argsOnly = true)
	private float lh_miracle_road$modifyVariableAtHeal(float amount) {
		if (amount < 0) {
			return amount;
		}

		if (((LivingEntity) (Object) this) instanceof Player player) {
			var attribute = ((AttributeInstanceAccess) player.getAttribute(LHMiracleRoadAttributes.HEALING));
            if (attribute != null) {
                amount = (float) attribute.lh_miracle_road$computeIncreasedValueForInitial(amount);
            }
        }
		return amount;
	}

	@Inject(method = "getJumpPower", at = @At("RETURN"), cancellable = true)
	private void lh_miracle_road$injectAtGetJumpVelocity(CallbackInfoReturnable<Float> cir) {
		if (((LivingEntity) (Object) this) instanceof Player player) {
			var attribute = ((AttributeInstanceAccess) player.getAttribute(LHMiracleRoadAttributes.JUMP));
            if (attribute != null) {
                cir.setReturnValue((float) attribute.lh_miracle_road$computeIncreasedValueForInitial(cir.getReturnValueF()));
            }
        }
	}

	@ModifyVariable(method = "calculateFallDamage", at = @At("STORE"), ordinal = 2)
	private float lh_miracle_road$modifyVariableAtComputeFallDamage(float reduction) {
		if (((LivingEntity) (Object) this) instanceof Player player) {
			var attribute = ((AttributeInstanceAccess) player.getAttribute(LHMiracleRoadAttributes.JUMP));
            if (attribute != null) {
                reduction += (float) ((attribute.lh_miracle_road$computeIncreasedValueForInitial(1.0f) - 1.0f) * 10.0f);
            }

            if(CatRing.getIsEquipCatRing(player)){
				reduction += 20;
			}
		}
		return reduction;
	}

	@Inject(method = "dropAllDeathLoot", at = @At("TAIL"))
	private void lh_miracle_road$injectAtDrop(DamageSource source, CallbackInfo ci) {
		int hp = (int) LHMiracleRoadTool.getAttributeValue(this.getAttribute(Attributes.MAX_HEALTH));
		int atk = (int) LHMiracleRoadTool.getAttributeValue(this.getAttribute(Attributes.ATTACK_DAMAGE));
		int arm = (int) LHMiracleRoadTool.getAttributeValue(this.getAttribute(Attributes.ARMOR));
		int atou = (int) LHMiracleRoadTool.getAttributeValue(this.getAttribute(Attributes.ARMOR_TOUGHNESS));
		int buff = (int) this.getActiveEffects().stream().map(MobEffectInstance::getEffect).filter(MobEffect::isBeneficial).count();
        if (source.getEntity() instanceof ServerPlayer killer) {
			killer.getCapability(PlayerOccupationAttributeProvider.PLAYER_OCCUPATION_ATTRIBUTE_PROVIDER).ifPresent(playerOccupationAttribute -> {
				LivingEntity target = ((LivingEntity) (Object) this);
				entityDroppedXp = Math.max(entityDroppedXp,15);
//				int occupationExperience = (int) (entityDroppedXp * LHMiracleRoadConfig.COMMON.EMPIRICAL_BASE_MULTIPLIER.get());

				long expValue = LHMiracleRoadTool.evaluateSoulReward(entityDroppedXp, hp, atk, arm, atou, buff);
				AttributeInstance attributeInstance = killer.getAttribute(LHMiracleRoadAttributes.SOUL_INCREASE);
				if (attributeInstance != null) {
					expValue = (long) (expValue * attributeInstance.getValue());
				}
				long killerSoulStart = playerOccupationAttribute.getOccupationExperience();
				playerOccupationAttribute.addOccupationExperience(expValue);
				ParticleTool.getRotatingSoulParticle((ServerLevel) killer.level(), killer,expValue,200,2,1000,target);
				SyncTool.synchronizationSoul(playerOccupationAttribute.getOccupationExperience(),killer,killerSoulStart);

				if(LHMiracleRoadConfig.COMMON.IS_EXP_SHARING.get()) {
					double range = 64.0;
					ServerLevel level = killer.serverLevel();
					List<ServerPlayer> nearbyPlayers = level.getEntitiesOfClass(
							ServerPlayer.class,
							killer.getBoundingBox().inflate(range, range, range),
							p -> !p.equals(killer)
					);

					if (!nearbyPlayers.isEmpty()) {
						long sharedExp = (long) (expValue * LHMiracleRoadConfig.COMMON.EXP_SHARING_PERCENTAGE.get());

						for (ServerPlayer p : nearbyPlayers) {
							p.getCapability(PlayerOccupationAttributeProvider.PLAYER_OCCUPATION_ATTRIBUTE_PROVIDER).ifPresent(attr -> {
								long pSoulStart = attr.getOccupationExperience();
								attr.addOccupationExperience(sharedExp);
								SyncTool.synchronizationSoul(attr.getOccupationExperience(),p,pSoulStart);
							});
							ParticleTool.getRotatingSoulParticle((ServerLevel) p.level(), p, expValue, (int) (30 * LHMiracleRoadConfig.COMMON.EXP_SHARING_PERCENTAGE.get()), 2, 1000, target);
						}
					}
				}

			});
		}
	}

	@ModifyArg(method = "dropExperience", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ExperienceOrb;award(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;I)V"), index = 2)
	private int lh_miracle_road$injectAtDropXp(int droppedXp) {
		entityDroppedXp = droppedXp;
		return droppedXp;
	}

	@Inject(at = @At(value = "HEAD"), method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z", cancellable = true)
	private void lh_miracle_road$addEffect(MobEffectInstance p_147208_, Entity p_147209_, CallbackInfoReturnable<Boolean> cir) {
		if (((LivingEntity) (Object) this) instanceof Player player) {
			if (RadianceRing.getIsEquipRadianceRing(player)) {
				if (p_147208_.getEffect().isBeneficial()) return;
				cir.cancel();
				cir.setReturnValue(false);
			}
		}
	}

	@ModifyArg(method = "getDamageAfterArmorAbsorb", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/damagesource/CombatRules;getDamageAfterAbsorb(FFF)F"), index = 1)
	private float modifyArmor(float armor) {
		DamageSource source = CURRENT_SOURCE.get();
		if (source == null) return armor;
		if (source.getEntity() instanceof LivingEntity attacker) {
			var attribute = ((AttributeInstanceAccess) attacker.getAttribute(LHMiracleRoadAttributes.ARMOR_PENETRATION));

			if (attribute != null) {
				double penetration = attribute.lh_miracle_road$computeIncreasedValueForInitial(1) - 1;
				penetration = Mth.clamp(penetration, 0F, 1F);
				armor *= (float) (1F - penetration);
			}
		}
		return armor;
	}

	@Inject(method = "getDamageAfterArmorAbsorb", at = @At("HEAD")
	) private void captureSource(DamageSource source, float damage, CallbackInfoReturnable<Float> cir) {
		CURRENT_SOURCE.set(source);
	}

	@Inject(method = "getDamageAfterArmorAbsorb", at = @At("RETURN"))
	private void clearSource(DamageSource source, float damage, CallbackInfoReturnable<Float> cir) {
		CURRENT_SOURCE.remove();
	}

}

