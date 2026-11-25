package dev.pvpoverhaul.vexbot;

import vexbot.bot.ai.WeaponSelector.WeaponType;

public final class VexBotWeaponTypes {
    private VexBotWeaponTypes() {}

    public static WeaponType adapt(WeaponType original, String namespace, String path, boolean bow, boolean crossbow, boolean spear) {
        if (original != WeaponType.OTHER) return original;
        if (bow) return WeaponType.BOW;
        if (crossbow) return WeaponType.CROSSBOW;
        if (spear) return WeaponType.SWORD;
        if (!"pvpplus".equals(namespace)) return original;
        if (path.endsWith("_battleaxe")) return WeaponType.AXE;
        if (path.endsWith("_knife") || path.endsWith("_spear") || path.endsWith("_halberd")
            || path.endsWith("_hammer") || path.endsWith("_flail") || path.endsWith("_scythe")
            || path.equals("hellfork")) return WeaponType.SWORD;
        return original;
    }
}
