package dev.pvpoverhaul.vexbot;

import vexbot.bot.ai.WeaponSelector.WeaponType;

public final class VexBotCompatibilityChecks {
    private VexBotCompatibilityChecks() {}

    public static void main(String[] args) {
        check(WeaponType.OTHER, "pvpplus", "iron_knife", false, false, false, WeaponType.SWORD);
        check(WeaponType.OTHER, "pvpplus", "netherite_battleaxe", false, false, false, WeaponType.AXE);
        check(WeaponType.OTHER, "pvpplus", "rose_gold_halberd", false, false, false, WeaponType.SWORD);
        check(WeaponType.OTHER, "pvpplus", "tier_bow", true, false, false, WeaponType.BOW);
        check(WeaponType.OTHER, "pvpplus", "tier_crossbow", false, true, false, WeaponType.CROSSBOW);
        check(WeaponType.OTHER, "minecraft", "iron_spear", false, false, true, WeaponType.SWORD);
        check(WeaponType.OTHER, "othermod", "iron_knife", false, false, false, WeaponType.OTHER);
        check(WeaponType.BOW, "pvpplus", "tier_bow", true, false, false, WeaponType.BOW);
    }

    private static void check(WeaponType original, String namespace, String path, boolean bow, boolean crossbow,
                              boolean spear, WeaponType expected) {
        WeaponType actual = VexBotWeaponTypes.adapt(original, namespace, path, bow, crossbow, spear);
        if (actual != expected) throw new AssertionError(path + ": expected " + expected + ", got " + actual);
    }
}
