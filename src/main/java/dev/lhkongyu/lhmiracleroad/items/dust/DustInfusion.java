package dev.lhkongyu.lhmiracleroad.items.dust;

import dev.lhkongyu.lhmiracleroad.attributes.AttributeInstanceAccess;
import dev.lhkongyu.lhmiracleroad.attributes.LHMiracleRoadAttributes;
import dev.lhkongyu.lhmiracleroad.tool.GemTool;
import dev.lhkongyu.lhmiracleroad.tool.LHMiracleRoadTool;
import dev.lhkongyu.lhmiracleroad.tool.NameTool;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.ItemAttributeModifierEvent;

import java.util.UUID;
import java.util.function.Supplier;

public final class DustInfusion {
    public static final int DURATION_TICKS = 30 * 20;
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

    public record Coating(Type type, long endTick) {
        public float remainingFraction(long gameTime, float partialTick) {
            double remaining = (double) endTick - gameTime - partialTick;
            return (float) Math.max(0.0, Math.min(1.0, remaining / DURATION_TICKS));
        }

        private CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("type", type.gem());
            tag.putLong("end_tick", endTick);
            return tag;
        }

        private static Coating load(CompoundTag tag) {
            if (tag == null || !tag.contains("end_tick", Tag.TAG_LONG)) return null;
            Type type = Type.byGem(tag.getString("type"));
            return type == null ? null : new Coating(type, tag.getLong("end_tick"));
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
        weapon.addTagElement(TAG, new Coating(type, gameTime + DURATION_TICKS).save());
    }

    private static boolean matchesGem(ItemStack weapon, Type type) {
        String gem = GemTool.getInfusion(weapon);
        return gem.isEmpty() || gem.equals(type.gem());
    }

    public static Coating getActive(ItemStack weapon, long gameTime) {
        Coating coating = Coating.load(weapon.getTagElement(TAG));
        return coating != null && coating.endTick() > gameTime && matchesGem(weapon, coating.type())
                ? coating : null;
    }

    public static void removeExpired(ItemStack weapon, long gameTime) {
        if (weapon.getTagElement(TAG) != null && getActive(weapon, gameTime) == null) {
            weapon.removeTagKey(TAG);
        }
    }

    public static void addModifier(ItemAttributeModifierEvent event) {
        ItemStack weapon = event.getItemStack();
        Coating coating = Coating.load(weapon.getTagElement(TAG));
        if (coating == null || !matchesGem(weapon, coating.type())) return;
        // The equipment update needs the old tagged stack's modifier to remove it on expiration.
        Type type = coating.type();
        event.addModifier(type.attribute.get(), new AttributeModifier(MODIFIER_ID,
                "lh_dust_" + type.gem(), type.amount, AttributeModifier.Operation.ADDITION));
    }

    public static void snapshotProjectile(Projectile projectile, Coating coating) {
        // An empty snapshot also distinguishes an uncoated shot from the shooter's current weapon.
        projectile.getPersistentData().put(PROJECTILE_TAG, coating == null ? new CompoundTag() : coating.save());
    }

    public static Type getAttackType(LivingEntity attacker, Entity directEntity) {
        long gameTime = attacker.level().getGameTime();
        if (directEntity instanceof Projectile projectile
                && projectile.getPersistentData().contains(PROJECTILE_TAG, Tag.TAG_COMPOUND)) {
            Coating launched = Coating.load(projectile.getPersistentData().getCompound(PROJECTILE_TAG));
            return launched != null && launched.endTick() > gameTime ? launched.type() : null;
        }
        Coating held = getActive(attacker.getMainHandItem(), gameTime);
        return held == null ? null : held.type();
    }

    public static double attackAttribute(LivingEntity attacker, Attribute attribute, Type attackType) {
        var instance = attacker.getAttribute(attribute);
        if (instance == null) return 0.0;
        var heldModifier = instance.getModifier(MODIFIER_ID);
        double actualBonus = attackType != null && attackType.attribute.get() == attribute ? attackType.amount : 0;
        double adjustment = actualBonus - (heldModifier == null ? 0 : heldModifier.getAmount());
        return adjustment == 0 ? instance.getValue()
                : ((AttributeInstanceAccess) instance).lh_miracle_road$computeIncreasedValueForInitial(adjustment);
    }
}
