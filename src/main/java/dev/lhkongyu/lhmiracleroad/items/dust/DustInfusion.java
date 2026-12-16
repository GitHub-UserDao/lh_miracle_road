package dev.lhkongyu.lhmiracleroad.items.dust;

import dev.lhkongyu.lhmiracleroad.attributes.AttributeInstanceAccess;
import dev.lhkongyu.lhmiracleroad.items.gem.AttributeGem;
import dev.lhkongyu.lhmiracleroad.attributes.LHMiracleRoadAttributes;
import dev.lhkongyu.lhmiracleroad.config.LHMiracleRoadConfig;
import dev.lhkongyu.lhmiracleroad.tool.GemTool;
import dev.lhkongyu.lhmiracleroad.tool.LHMiracleRoadTool;
import dev.lhkongyu.lhmiracleroad.tool.NameTool;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.ItemAttributeModifierEvent;

import java.util.UUID;
import java.util.function.Supplier;

public final class DustInfusion {
    public static final int DEFAULT_DURATION_SECONDS = 90;
    public static final double DEFAULT_MATCHING_GEM_BONUS_MULTIPLIER = 0.5;
    private static final String TAG = "lh_dust";
    private static final String PROJECTILE_TAG = "lhmiracleroad:projectile_dust";
    private static final UUID MODIFIER_ID = UUID.fromString("6b004e6c-3a03-4c0e-b3db-93a7dd247d54");

    private DustInfusion() {}

    public enum Type {
        FLAME(NameTool.FLAME, () -> LHMiracleRoadAttributes.FLAME_ATTRIBUTE_DAMAGE, 5),
        LIGHTNING(NameTool.LIGHTNING, () -> LHMiracleRoadAttributes.LIGHTNING_ATTRIBUTE_DAMAGE, 5),
        DARK(NameTool.DARK, () -> LHMiracleRoadAttributes.DARK_ATTRIBUTE_DAMAGE, 5),
        BLOOD(NameTool.BLOOD, () -> LHMiracleRoadAttributes.ABNORMAL_BLEED_BUILDUP, 32),
        POISON(NameTool.POISON, () -> LHMiracleRoadAttributes.ABNORMAL_POISON_BUILDUP, 32),
        ICE(NameTool.ICE, () -> LHMiracleRoadAttributes.ABNORMAL_FROST_BUILDUP, 32),
        HOLY(NameTool.HOLY, () -> LHMiracleRoadAttributes.HOLY_ATTRIBUTE_DAMAGE, 5),
        SOUL(NameTool.SOUL, () -> LHMiracleRoadAttributes.SOUL_ATTRIBUTE_DAMAGE, 5),
        BLACK_FLAME(NameTool.BLACK_FLAME, () -> LHMiracleRoadAttributes.BLACK_FLAME_ATTRIBUTE_DAMAGE, 5),
        SAKURA(NameTool.SAKURA, () -> LHMiracleRoadAttributes.ABNORMAL_SAKURA_SLASH_BUILDUP, 32);

        private final String gem;
        private final Supplier<Attribute> attribute;
        private final int amount;

        Type(String gem, Supplier<Attribute> attribute, int amount) {
            this.gem = gem;
            this.attribute = attribute;
            this.amount = amount;
        }

        public String gem() {
            return gem;
        }

        private static Type byGem(String gem) {
            return switch (gem) {
                case NameTool.FLAME -> FLAME;
                case NameTool.LIGHTNING -> LIGHTNING;
                case NameTool.DARK -> DARK;
                case NameTool.BLOOD -> BLOOD;
                case NameTool.POISON -> POISON;
                case NameTool.ICE -> ICE;
                case NameTool.HOLY -> HOLY;
                case NameTool.SOUL -> SOUL;
                case NameTool.BLACK_FLAME -> BLACK_FLAME;
                case NameTool.SAKURA -> SAKURA;
                default -> null;
            };
        }
    }

    public record Coating(Type type, long endTick, int durationTicks,
                          double matchingGemBonusMultiplier, boolean matchingGem) {
        private double amount() {
            return matchingGem ? type.amount * matchingGemBonusMultiplier : type.amount;
        }

        public float remainingFraction(long gameTime, float partialTick) {
            double remaining = (double) endTick - gameTime - partialTick;
            return (float) Math.max(0.0, Math.min(1.0, remaining / durationTicks));
        }

        private CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("type", type.gem());
            tag.putLong("end_tick", endTick);
            tag.putInt("duration_ticks", durationTicks);
            tag.putDouble("matching_gem_bonus_multiplier", matchingGemBonusMultiplier);
            if (matchingGem) tag.putBoolean("reduced", true);
            return tag;
        }

        private static Coating load(CompoundTag tag) {
            if (tag == null || !tag.contains("end_tick", Tag.TAG_LONG)) return null;
            Type type = Type.byGem(tag.getString("type"));
            if (type == null) return null;
            int durationTicks = tag.getInt("duration_ticks");
            if (durationTicks <= 0) durationTicks = DEFAULT_DURATION_SECONDS * 20;
            double matchingGemBonusMultiplier = tag.contains("matching_gem_bonus_multiplier", Tag.TAG_DOUBLE)
                    ? tag.getDouble("matching_gem_bonus_multiplier") : DEFAULT_MATCHING_GEM_BONUS_MULTIPLIER;
            return new Coating(type, tag.getLong("end_tick"), durationTicks, matchingGemBonusMultiplier,
                    tag.getBoolean("reduced"));
        }
    }

    static boolean canApply(ItemStack weapon, Type type, long gameTime) {
        if (weapon.isEmpty() || !(LHMiracleRoadTool.itemIsWeaponsAll(weapon)
                || LHMiracleRoadTool.itemIsMagicStaff(weapon)) || !matchesGem(weapon, type)) {
            return false;
        }
        Coating current = getActive(weapon, gameTime);
        return current == null || current.type() != type;
    }

    static void apply(ItemStack weapon, Type type, long gameTime) {
        var config = LHMiracleRoadConfig.COMMON;
        int durationTicks = config.POWDER_DURATION_SECONDS.get() * 20;
        double matchingGemBonusMultiplier = config.POWDER_MATCHING_GEM_BONUS_MULTIPLIER.get();
        weapon.addTagElement(TAG, new Coating(type, gameTime + durationTicks, durationTicks,
                matchingGemBonusMultiplier, false).save());
    }

    private static boolean matchesGem(ItemStack weapon, Type type) {
        String gem = GemTool.getInfusion(weapon);
        return gem.isEmpty() || gem.equals(type.gem());
    }

    private static Coating getWeaponCoating(ItemStack weapon) {
        Coating coating = Coating.load(weapon.getTagElement(TAG));
        if (coating == null) return null;

        String gem = GemTool.getInfusion(weapon);
        if (!gem.isEmpty() && !gem.equals(coating.type().gem())) return null;
        boolean matchingGem = !gem.isEmpty() && !GemTool.hasFixedInfusion(weapon);
        return new Coating(coating.type(), coating.endTick(), coating.durationTicks(),
                coating.matchingGemBonusMultiplier(), matchingGem);
    }

    public static Coating getActive(ItemStack weapon, long gameTime) {
        Coating coating = getWeaponCoating(weapon);
        return coating != null && coating.endTick() > gameTime ? coating : null;
    }

    public static void removeExpired(ItemStack weapon, long gameTime) {
        if (weapon.getTagElement(TAG) != null && getActive(weapon, gameTime) == null) {
            weapon.removeTagKey(TAG);
        }
    }

    public static void addModifier(ItemAttributeModifierEvent event) {
        Coating coating = getWeaponCoating(event.getItemStack());
        if (coating == null) return;
        // The equipment update needs the old tagged stack's modifier to remove it on expiration.
        Type type = coating.type();
        event.addModifier(type.attribute.get(), new AttributeModifier(MODIFIER_ID,
                "lh_dust_" + type.gem(), coating.amount(), AttributeModifier.Operation.ADDITION));
    }

    public static void snapshotProjectile(Projectile projectile, Coating coating) {
        // An empty snapshot also distinguishes an uncoated shot from the shooter's current weapon.
        projectile.getPersistentData().put(PROJECTILE_TAG, coating == null ? new CompoundTag() : coating.save());
    }

    public static Coating getAttackCoating(LivingEntity attacker, Entity directEntity) {
        long gameTime = attacker.level().getGameTime();
        if (directEntity instanceof Projectile projectile
                && projectile.getPersistentData().contains(PROJECTILE_TAG, Tag.TAG_COMPOUND)) {
            Coating launched = Coating.load(projectile.getPersistentData().getCompound(PROJECTILE_TAG));
            return launched != null && launched.endTick() > gameTime ? launched : null;
        }
        return getActive(attacker.getMainHandItem(), gameTime);
    }

    public static double attackAttribute(LivingEntity attacker, Attribute attribute, Coating coating) {
        var instance = attacker.getAttribute(attribute);
        double gemBonus = 0;
        if (!(attacker instanceof Player)) {
            // 生物刚换装时，主手宝石修饰符可能还没有写入实体属性。
            ItemStack weapon = attacker.getMainHandItem();
            Type gem = Type.byGem(GemTool.getInfusion(weapon));
            if (gem != null && gem.attribute.get() == attribute && !GemTool.hasFixedInfusion(weapon)
                    && (instance == null || (instance.getModifier(AttributeGem.DAMAGE_MODIFIER_ID) == null
                    && instance.getModifier(AttributeGem.BUILDUP_MODIFIER_ID) == null))) {
                for (AttributeModifier modifier : weapon.getAttributeModifiers(EquipmentSlot.MAINHAND).get(attribute)) {
                    if (modifier.getId().equals(AttributeGem.DAMAGE_MODIFIER_ID)
                            || modifier.getId().equals(AttributeGem.BUILDUP_MODIFIER_ID)) {
                        gemBonus = modifier.getAmount();
                        break;
                    }
                }
            }
        }
        if (instance == null) return gemBonus;
        var heldModifier = instance.getModifier(MODIFIER_ID);
        double actualBonus = coating != null && coating.type().attribute.get() == attribute ? coating.amount() : 0;
        double adjustment = gemBonus + actualBonus - (heldModifier == null ? 0 : heldModifier.getAmount());
        return adjustment == 0 ? instance.getValue()
                : ((AttributeInstanceAccess) instance).lh_miracle_road$computeIncreasedValueForInitial(adjustment);
    }
}
