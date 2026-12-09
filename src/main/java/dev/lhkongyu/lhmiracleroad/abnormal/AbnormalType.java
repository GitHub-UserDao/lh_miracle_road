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
            case BLACK_FLAME -> 0.2F + targetMaxHealth * 0.002F;
            case SAKURA_SLASH -> (float) (0.5 + attackerAttackDamage * 0.005);
            default -> throw new IllegalStateException("No timed damage for " + this);
        };
    }
}
