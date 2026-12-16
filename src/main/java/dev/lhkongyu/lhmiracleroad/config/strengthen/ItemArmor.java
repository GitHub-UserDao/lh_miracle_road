package dev.lhkongyu.lhmiracleroad.config.strengthen;

public class ItemArmor extends StrengthenConfig.StrengthenLevel {
    int lv;
    double durability_magnification;
    double armor;
    double armor_toughness;

    public int getLv() {
        return lv;
    }

    public double getDurability_magnification() {
        return durability_magnification;
    }

    public double getArmor() {
        return armor;
    }

    public double getArmor_toughness() {
        return armor_toughness;
    }
}
