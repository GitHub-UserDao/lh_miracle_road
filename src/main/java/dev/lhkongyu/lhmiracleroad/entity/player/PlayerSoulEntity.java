package dev.lhkongyu.lhmiracleroad.entity.player;

import com.mojang.authlib.GameProfile;
import dev.lhkongyu.lhmiracleroad.capability.PlayerOccupationAttributeProvider;
import dev.lhkongyu.lhmiracleroad.config.LHMiracleRoadConfig;
import dev.lhkongyu.lhweaponstrengthen.client.particle.soul.SoulParticleOption;
import dev.lhkongyu.lhmiracleroad.registry.EntityRegistry;
import dev.lhkongyu.lhmiracleroad.tool.LHMiracleRoadTool;
import dev.lhkongyu.lhmiracleroad.tool.SoulAmounts;
import dev.lhkongyu.lhmiracleroad.tool.SyncTool;
import dev.lhkongyu.lhweaponstrengthen.tool.particle.ParticleTool;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraftforge.fluids.FluidType;

import java.math.RoundingMode;
import java.util.Optional;
import java.util.UUID;

public class PlayerSoulEntity extends Entity {

    private BlockPos lastLightPos; // 记录上一次光源位置

    private UUID ownerUUID;

    private Entity cachedOwner;

    private long soulCount;

    private static final EntityDataAccessor<Integer> DURATION = SynchedEntityData.defineId(PlayerSoulEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<UUID>> SOUL_UUID = SynchedEntityData.defineId(PlayerSoulEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<String> SOUL_NAME = SynchedEntityData.defineId(PlayerSoulEntity.class, EntityDataSerializers.STRING);

    public Entity getOwner() {
        if (this.cachedOwner != null && !this.cachedOwner.isRemoved()) {
            return this.cachedOwner;
        } else if (this.ownerUUID != null && this.level() instanceof ServerLevel) {
            this.cachedOwner = ((ServerLevel)this.level()).getEntity(this.ownerUUID);
            return this.cachedOwner;
        } else {
            return null;
        }
    }

    public void setOwner(Entity owner) {
        if (owner != null) {
            this.ownerUUID = owner.getUUID();
            this.cachedOwner = owner;

            this.setCustomName(owner.getDisplayName());
            this.setCustomNameVisible(true);
        }
    }

    public int getDuration() {
        return this.getEntityData().get(DURATION);
    }

    public void setDuration(int duration) {
        this.getEntityData().set(DURATION, duration);
    }

    public long getSoulCount() {
        return soulCount;
    }

    public void setSoulCount(long soulCount) {
        this.soulCount = Math.max(0L, soulCount);
    }

    public PlayerSoulEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    private GameProfile profile;

    public PlayerSoulEntity(Level level,Player owner) {
        this(EntityRegistry.PLAYER_SOUL.get(), level);
        setOwner(owner);
        this.setDuration(LHMiracleRoadTool.getDuration(1800));
        this.setInvulnerable(true);
        this.setNoGravity(true);
        owner.getCapability(PlayerOccupationAttributeProvider.PLAYER_OCCUPATION_ATTRIBUTE_PROVIDER).ifPresent(playerOccupationAttribute -> {
            long balance = playerOccupationAttribute.getOccupationExperience();
            long retained = SoulAmounts.scale(balance, LHMiracleRoadConfig.COMMON.SOUL_LOSS_COUNT.get(), RoundingMode.DOWN);
            this.setSoulCount(balance - retained);
        });

        setSoulProfile(owner.getGameProfile());
        if (LHMiracleRoadConfig.COMMON.DARK_SOUL.get()) {
            LHMiracleRoadTool.SOUL_ENTITY_MAP.put(owner.getUUID(), this);
        }
    }

    public void setSoulProfile(GameProfile profile) {
        this.profile = profile;
        this.getEntityData().set(SOUL_NAME, profile.getName());
        this.getEntityData().set(SOUL_UUID, Optional.ofNullable(profile.getId()));
    }

    public GameProfile getProfile() {
        if (this.profile == null && this.level().isClientSide) {
            Optional<UUID> uuidOpt = this.getEntityData().get(SOUL_UUID);
            String name = this.getEntityData().get(SOUL_NAME);
//            String soul = I18n.get("entity.lhmiracleroad.soul");
            if (uuidOpt.isPresent() && !name.isEmpty()) {
                this.profile = new GameProfile(uuidOpt.get(), name);
            }
        }
        return this.profile;
    }

    public void trailParticles() {
        if (!this.level().isClientSide && tickCount % 5 == 0) {
            level().getServer().getPlayerList().getPlayers().forEach(player -> {
                ((ServerLevel) level()).sendParticles(player,new SoulParticleOption(-1), true, this.getX(), this.getY() + this.getBbHeight() * .25f, this.getZ(), 4, 0.25, 0.25, 0.25,0.05);
            });
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (tickCount > getDuration()) {
            this.clean();
        }
        trailParticles();

        if (tickCount == 1 || lastLightPos == null) {
            // 更新光源位置
            BlockPos currentPos = this.blockPosition();
            if (lastLightPos == null || !lastLightPos.equals(currentPos)) {
                // 移除旧位置光源
                if (lastLightPos != null) {
                    level().setBlock(lastLightPos, Blocks.AIR.defaultBlockState(), 3);
                }
                // 设置新位置光源（使用隐形光源方块，如 light_block）
                level().setBlock(currentPos, Blocks.LIGHT.defaultBlockState()
                        .setValue(LightBlock.LEVEL, LightBlock.MAX_LEVEL), 3);
                lastLightPos = currentPos;
            }
        }
    }

    public void clean() {
        // 实体消失时移除光源
        if (lastLightPos != null) {
            level().setBlock(lastLightPos, Blocks.AIR.defaultBlockState(), 3);
        }
        super.discard();
    }

    public void getSoul(Player player,Level level){
        Entity owner = getOwner();
        if (owner == null || isRemoved() || !(player instanceof ServerPlayer serverPlayer)
                || !(level instanceof ServerLevel serverLevel)) return;
        player.getCapability(PlayerOccupationAttributeProvider.PLAYER_OCCUPATION_ATTRIBUTE_PROVIDER).ifPresent(playerOccupationAttribute -> {
            long soulCount = owner.equals(player) ? getSoulCount()
                    : SoulAmounts.scale(getSoulCount(), 0.3, RoundingMode.DOWN);

            ParticleTool.getSoulParticle(serverLevel, serverPlayer, soulCount, 150, 200, this);
            long previousSouls = playerOccupationAttribute.getOccupationExperience();
            playerOccupationAttribute.addOccupationExperience(soulCount);
            SyncTool.synchronizationSoul(playerOccupationAttribute.getOccupationExperience(), serverPlayer, previousSouls);
            clean();
        });
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (source.getEntity() instanceof Player attacker) {
            getSoul(attacker, this.level());
            return false;
        }
        return false;
    }

    @Override
    public void defineSynchedData() {
        this.getEntityData().define(DURATION, LHMiracleRoadTool.getDuration(1));
        this.getEntityData().define(SOUL_UUID, Optional.empty());
        this.getEntityData().define(SOUL_NAME, "");
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compoundTag) {
        compoundTag.putInt("Duration", this.getDuration());
        compoundTag.putLong("SoulCount", this.getSoulCount());

        if (this.ownerUUID != null) {
            compoundTag.putUUID("Owner", this.ownerUUID);
        }

        if (this.getCustomName() != null) {
            compoundTag.putString("CustomName", Component.Serializer.toJson(this.getCustomName()));
        }
        compoundTag.putBoolean("CustomNameVisible", this.isCustomNameVisible());

        Optional<UUID> uuidOpt = this.getEntityData().get(SOUL_UUID);
        if (uuidOpt.isPresent()) {
            compoundTag.putUUID("SoulUUID", uuidOpt.get());
        }
        compoundTag.putString("SoulName", this.getEntityData().get(SOUL_NAME));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compoundTag) {
        this.setDuration(compoundTag.getInt("Duration"));
        this.setSoulCount(SoulAmounts.readSaved(compoundTag, "SoulCount"));
        if (compoundTag.hasUUID("Owner")) {
            this.ownerUUID = compoundTag.getUUID("Owner");
            this.cachedOwner = null;
        }

        if (compoundTag.contains("CustomName", 8)) {
            this.setCustomName(Component.Serializer.fromJson(compoundTag.getString("CustomName")));
        }
        this.setCustomNameVisible(compoundTag.getBoolean("CustomNameVisible"));

        if (compoundTag.contains("SoulName")) {
            this.getEntityData().set(SOUL_NAME, compoundTag.getString("SoulName"));
        }
        if (compoundTag.hasUUID("SoulUUID")) {
            this.getEntityData().set(SOUL_UUID, Optional.of(compoundTag.getUUID("SoulUUID")));
        }
    }

    //不让流体推动法术实体
    @Override
    public boolean isPushedByFluid(FluidType type) {
        return false;
    }

    @Override
    public boolean isOnFire() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return true; // 允许玩家右键交互
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        // 此处逻辑由事件监听器处理，这里只需返回 SUCCESS 允许交互
        return InteractionResult.SUCCESS;
    }

    // 允许实体被选中
    @Override
    public boolean isPickable() {
        return true;
    }

}
