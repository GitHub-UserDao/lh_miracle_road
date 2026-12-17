package dev.lhkongyu.lhmiracleroad.config.strengthen;

public class ItemMagicStaff extends StrengthenConfig.StrengthenLevel {
    int lv;
    double durability_magnification;
    double magic_damage;
    Double ars_spell_damage;

    public static double defaultArsDamage(double magicDamage) {
        return magicDamage * 10;
    }

    public double getArsSpellDamage() {
        return ars_spell_damage == null ? defaultArsDamage(magic_damage) : ars_spell_damage;
    }

    public int getLv() {
        return lv;
    }

    public double getDurability_magnification() {
        return durability_magnification;
    }

    public double getMagic_damage() {
        return magic_damage;
    }
}
