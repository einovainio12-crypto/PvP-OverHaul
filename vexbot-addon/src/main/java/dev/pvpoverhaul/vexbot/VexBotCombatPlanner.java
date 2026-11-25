package dev.pvpoverhaul.vexbot;

import dev.pvpoverhaul.Balance;
import dev.pvpoverhaul.Enchantments;
import dev.pvpoverhaul.SkillPayload;
import dev.pvpoverhaul.Skills;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import vexbot.api.VexBotApi;

public final class VexBotCombatPlanner {
    private VexBotCombatPlanner() {}

    public static void tick(ServerPlayer bot, LivingEntity target) {
        if (bot == null || !(bot.level() instanceof ServerLevel level)
            || !VexBotApi.isBot(level.getServer(), bot.getGameProfile().name())) return;
        if (target == null || !Skills.validTarget(bot, target, false)) {
            Skills.clearBotTargetLock(bot);
            return;
        }

        double distance = bot.distanceToSqr(target);
        boolean rangedEngagement = distance > 64 && distance <= Balance.LOCK_RANGE * Balance.LOCK_RANGE;
        if (rangedEngagement) Skills.setBotTargetLock(bot, target);
        else Skills.clearBotTargetLock(bot);

        if (rangedEngagement) Skills.fireDeadEyeForBot(bot, target);

        if (bot.isFallFlying()) {
            ItemStack elytra = bot.getItemBySlot(EquipmentSlot.CHEST);
            int overload = Enchantments.level(bot, elytra, "overload");
            if (overload > 0) Skills.activateBotSkill(bot, SkillPayload.OVERLOAD);
            else if (Enchantments.level(bot, elytra, "boost") > 0) Skills.activateBotSkill(bot, SkillPayload.BOOST);
        }

        if (!bot.onGround() && target.getY() > bot.getY() + 2)
            Skills.activateBotSkill(bot, SkillPayload.DOUBLE_JUMP);
    }

    public static void onDeath(ServerPlayer bot) {
        Skills.clearBotTargetLock(bot);
    }
}
