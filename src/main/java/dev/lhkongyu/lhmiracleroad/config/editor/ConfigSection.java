package dev.lhkongyu.lhmiracleroad.config.editor;

import net.minecraft.network.chat.Component;

import java.util.Locale;

public enum ConfigSection {
    OCCUPATION,
    STRENGTHEN,
    WEAPON_TYPES,
    EQUIPMENT,
    TROPHY,
    COMMON,
    SHOW_GUI_ATTRIBUTE,
    SOUL,
    CURIO,
    CLIENT;

    public boolean enabled() {
        return this != STRENGTHEN && this != WEAPON_TYPES;
    }

    public Component label() {
        return Component.translatable("lhmiracleroad.config_editor.section." + name().toLowerCase(Locale.ROOT));
    }
}
