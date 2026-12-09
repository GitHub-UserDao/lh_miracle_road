package dev.lhkongyu.lhmiracleroad.abnormal;

import java.util.UUID;

public class AbnormalData {
    private static final int DAMAGE_INTERVAL = 2;

    public float buildup;

    public int maxBuildup;

    public boolean active;

    public UUID lastAttacker;

    public long lastAttackTime;
    public long lastTriggerMillis = Long.MIN_VALUE;
    public long activeUntilTick;
    public long nextDamageTick;
    public double lastAttackDamage;

    public boolean triggeredWithin(long now, long duration) {
        return lastTriggerMillis != Long.MIN_VALUE && now >= lastTriggerMillis && now - lastTriggerMillis < duration;
    }

    public void startTimedDamage(long now) {
        active = true;
        buildup = 0;
        activeUntilTick = now + AbnormalType.TIMED_DURATION_TICKS;
        nextDamageTick = now + DAMAGE_INTERVAL;
    }

    public boolean refreshTimedDamage(long now) {
        if (!active || activeUntilTick < now) return false;
        activeUntilTick = now + AbnormalType.TIMED_DURATION_TICKS;
        return true;
    }

    public boolean takeDamageTick(long now) {
        if (!active || now > activeUntilTick || now < nextDamageTick) return false;
        nextDamageTick = now + DAMAGE_INTERVAL;
        return true;
    }
}
