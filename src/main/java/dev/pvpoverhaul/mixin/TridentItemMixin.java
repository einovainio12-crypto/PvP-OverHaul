package dev.pvpoverhaul.mixin;
import dev.pvpoverhaul.Combat;
import dev.pvpoverhaul.TridentCombat;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(TridentItem.class)
public abstract class TridentItemMixin {
    @Redirect(method={"use","releaseUsing"},at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/player/Player;isInWaterOrRain()Z"))
    private boolean pvp$depthStrider(Player player) { return player.isInWaterOrRain() || Combat.depthStriderRiptide(player); }

    @Inject(method="releaseUsing",at=@At("HEAD"),cancellable=true)
    private void pvp$riptideRestrictions(ItemStack stack,Level level,LivingEntity user,int remaining,CallbackInfoReturnable<Boolean> cir) {
        if(!(user instanceof Player player)||EnchantmentHelper.getTridentSpinAttackStrength(stack,player)<=0)return;
        if(player.getFoodData().getFoodLevel()<=0||player.isPassenger()||player.isFallFlying()
            ||player.getAbilities().flying||stack.nextDamageWillBreak())cir.setReturnValue(false);
    }

    @ModifyArgs(method="releaseUsing",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/projectile/Projectile;spawnProjectileFromRotation(Lnet/minecraft/world/entity/projectile/Projectile$ProjectileFactory;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;FFF)Lnet/minecraft/world/entity/projectile/Projectile;"))
    private void pvp$accurateImpalingThrow(Args args) {
        ItemStack stack=args.get(2);
        LivingEntity user=args.get(3);
        args.set(5,TridentCombat.launchSpeed(stack,args.get(5)));
        if(user instanceof Player)args.set(6,0.0f);
    }

    @ModifyArgs(method="releaseUsing",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/player/Player;push(DDD)V"))
    private void pvp$dolphinsGraceRiptide(Args args) {
        Player player=(Player)(Object)this;
        if(player.isInWater()&&player.hasEffect(MobEffects.DOLPHINS_GRACE)) {
            args.set(0,(double)args.get(0)*1.2);
            args.set(1,(double)args.get(1)*1.2);
            args.set(2,(double)args.get(2)*1.2);
        }
    }

    @Inject(method="releaseUsing",at=@At("RETURN"))
    private void pvp$safeRiptideFall(ItemStack stack,Level level,LivingEntity user,int remaining,CallbackInfoReturnable<Boolean> cir) {
        if(cir.getReturnValueZ()&&user instanceof Player player
            &&EnchantmentHelper.getTridentSpinAttackStrength(stack,player)>0) {
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.SLOW_FALLING,60,0,true,false,false));
        }
    }
}
