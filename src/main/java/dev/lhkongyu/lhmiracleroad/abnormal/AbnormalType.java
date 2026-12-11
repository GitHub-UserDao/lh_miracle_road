package dev.lhkongyu.lhmiracleroad.abnormal;

public enum AbnormalType {

    BLEED,
    FROST,
    POISON,
    BURN,
    BLACK_FLAME,
    SAKURA_SLASH;

    public static final int TIMED_DURATION_TICKS = 40;

    public boolean hasTimedDamage() {
        return this == BLACK_FLAME || this == SAKURA_SLASH;
    }

    public float damagePerPulse(float targetMaxHealth, double attackerAttackDamage) {
        return switch (this) {
            case BLACK_FLAME -> AbnormalTool.blackFlameDamagePerPulse(targetMaxHealth);
            case SAKURA_SLASH -> AbnormalTool.sakuraSlashDamagePerPulse(attackerAttackDamage);
            default -> throw new IllegalStateException("No timed damage for " + this);
        };
    }
}
