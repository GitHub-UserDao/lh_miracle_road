package dev.lhkongyu.lhmiracleroad.config.strengthen;

public class ItemWeapons extends StrengthenConfig.StrengthenLevel {
    int lv;
    double durability_magnification;
    double attack;
    double attack_speed;

    public int getLv() {
        return lv;
    }

    public double getDurability_magnification() {
        return durability_magnification;
    }

    public double getAttack() {
        return attack;
    }

    public double getAttack_speed() {
        return attack_speed;
    }
}
