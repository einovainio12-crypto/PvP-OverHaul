package dev.pvpoverhaul.vexbot.mixin;

import dev.pvpoverhaul.vexbot.VexBotCombatPlanner;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vexbot.bot.ai.SwordPvpController;

@Mixin(value = SwordPvpController.class, remap = false)
abstract class SwordPvpControllerMixin {
    @Shadow(remap = false) public abstract ServerPlayer getBot();
    @Shadow(remap = false) public abstract LivingEntity getTarget();

    @Inject(method = "tick", at = @At("TAIL"), remap = false)
    private void pvpplus$useAbilities(CallbackInfo ci) {
        VexBotCombatPlanner.tick(getBot(), getTarget());
    }
}
