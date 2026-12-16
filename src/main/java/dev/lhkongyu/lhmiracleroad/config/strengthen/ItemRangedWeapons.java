package dev.lhkongyu.lhmiracleroad.config.strengthen;

public class ItemRangedWeapons extends StrengthenConfig.StrengthenLevel {
    int lv;
    double durability_magnification;
    double ranged_attack;

    public int getLv() {
        return lv;
    }

    public double getDurability_magnification() {
        return durability_magnification;
    }

    public double getRanged_attack() {
        return ranged_attack;
    }
}
