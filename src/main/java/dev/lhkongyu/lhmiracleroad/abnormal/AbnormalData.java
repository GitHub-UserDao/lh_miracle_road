package dev.lhkongyu.lhmiracleroad.abnormal;

import java.util.UUID;

public class AbnormalData {

    public float buildup;

    public int maxBuildup;

    public boolean active;

    public UUID lastAttacker;

    public long lastAttackTime;
    public long lastTriggerMillis = Long.MIN_VALUE;

    public boolean triggeredWithin(long now, long duration) {
        return lastTriggerMillis != Long.MIN_VALUE && now >= lastTriggerMillis && now - lastTriggerMillis < duration;
    }
}
