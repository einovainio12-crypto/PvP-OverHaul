package dev.pvpoverhaul.mixin;
import dev.pvpoverhaul.Combat;
import dev.pvpoverhaul.Enchantments;
import dev.pvpoverhaul.TridentCombat;
import dev.pvpoverhaul.TridentFlightData;
import dev.pvpoverhaul.ThrownItemVisual;
import dev.pvpoverhaul.ThrownTridentReturnSlot;
import net.minecraft.network.syncher.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.entity.projectile.arrow.*;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(ThrownTrident.class)
public abstract class ThrownTridentMixin implements ThrownItemVisual, ThrownTridentReturnSlot, TridentFlightData {
    @Unique private static final EntityDataAccessor<ItemStack> PVP_VISUAL_ITEM=SynchedEntityData.defineId(ThrownTrident.class,EntityDataSerializers.ITEM_STACK);
    @Unique private int pvp$returnSlot=-1;
    @Unique private double pvp$travelledDistance;
    @Unique private net.minecraft.world.phys.Vec3 pvp$lastPosition;
    @Inject(method="defineSynchedData",at=@At("RETURN"))
    private void pvp$defineVisual(SynchedEntityData.Builder builder,CallbackInfo ci) { builder.define(PVP_VISUAL_ITEM,ItemStack.EMPTY); }
    @Inject(method={"<init>(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)V",
        "<init>(Lnet/minecraft/world/level/Level;DDDLnet/minecraft/world/item/ItemStack;)V"},at=@At("RETURN"))
    private void pvp$initialVisual(CallbackInfo ci) { pvp$syncVisual(); }
    @Inject(method="readAdditionalSaveData",at=@At("RETURN"))
    private void pvp$restoreVisual(ValueInput input,CallbackInfo ci) {
        pvp$syncVisual();
        pvp$travelledDistance=input.getDoubleOr("pvpplus_trident_distance",0);
        pvp$lastPosition=((ThrownTrident)(Object)this).position();
    }
    @Inject(method="<init>(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)V",at=@At("RETURN"))
    private void pvp$rememberReturnSlot(CallbackInfo ci) {
        ThrownTrident self=(ThrownTrident)(Object)this;
        if(self.getOwner() instanceof Player player)
            pvp$setReturnSlot(player.getUsedItemHand()==InteractionHand.OFF_HAND
                ? Inventory.SLOT_OFFHAND : player.getInventory().getSelectedSlot());
    }
    @Inject(method="addAdditionalSaveData",at=@At("RETURN"))
    private void pvp$saveReturnSlot(ValueOutput output,CallbackInfo ci) {
        if(pvp$returnSlot>=0) output.putInt("pvpplus_loyalty_return_slot",pvp$returnSlot);
        output.putDouble("pvpplus_trident_distance",pvp$travelledDistance);
    }
    @Inject(method="readAdditionalSaveData",at=@At("RETURN"))
    private void pvp$loadReturnSlot(ValueInput input,CallbackInfo ci) {
        pvp$returnSlot=input.getIntOr("pvpplus_loyalty_return_slot",-1);
    }
    @Inject(method="tryPickup",at=@At("HEAD"),cancellable=true)
    private void pvp$returnToOriginalSlot(Player player,CallbackInfoReturnable<Boolean> cir) {
        ThrownTrident self=(ThrownTrident)(Object)this;
        if(pvp$returnSlot<0 || !self.isNoPhysics() || self.getOwner()!=player
            || self.pickup!=AbstractArrow.Pickup.ALLOWED
            || self.getEntityData().get(dev.pvpoverhaul.mixin.TridentDataAccessor.pvp$loyalty())<=0) return;
        Inventory inventory=player.getInventory();
        if(pvp$returnSlot>=Inventory.INVENTORY_SIZE && pvp$returnSlot!=Inventory.SLOT_OFFHAND) return;
        ItemStack returned=self.getPickupItemStackOrigin().copy(),existing=inventory.getItem(pvp$returnSlot);
        if(existing.isEmpty()) inventory.setItem(pvp$returnSlot,returned);
        else if(existing.isStackable() && ItemStack.isSameItemSameComponents(existing,returned)
            && existing.getCount()<existing.getMaxStackSize()) existing.grow(returned.getCount());
        else return;
        cir.setReturnValue(true);
    }
    @Inject(method="tick",at=@At("HEAD"))
    private void pvp$refreshVisual(CallbackInfo ci) {
        ThrownTrident self=(ThrownTrident)(Object)this;
        if(!self.level().isClientSide()) {
            if(pvp$lastPosition!=null)pvp$travelledDistance+=self.position().distanceTo(pvp$lastPosition);
            pvp$lastPosition=self.position();
        }
        pvp$syncVisual();
    }
    @Unique private void pvp$syncVisual() {
        ThrownTrident self=(ThrownTrident)(Object)this;
        if(self.level().isClientSide()) return;
        ItemStack source=self.getPickupItemStackOrigin(),current=self.getEntityData().get(PVP_VISUAL_ITEM);
        ItemStack next=ThrownItemVisual.usesItemModel(source)?source:ItemStack.EMPTY;
        if(!ItemStack.isSameItemSameComponents(current,next) || current.getCount()!=(next.isEmpty()?0:1))
            self.getEntityData().set(PVP_VISUAL_ITEM,next.isEmpty()?ItemStack.EMPTY:next.copyWithCount(1));
    }
    @Override public ItemStack pvp$getVisualItem() { return ((ThrownTrident)(Object)this).getEntityData().get(PVP_VISUAL_ITEM); }
    @Override public void pvp$setReturnSlot(int slot) { pvp$returnSlot=slot; }
    @Redirect(method="onHitEntity",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/Entity;hurtOrSimulate(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private boolean pvp$weaponEffects(net.minecraft.world.entity.Entity victim,net.minecraft.world.damagesource.DamageSource source,float damage) {
        boolean hit=victim.hurtOrSimulate(source,damage);ThrownTrident self=(ThrownTrident)(Object)this;
        if(hit && self.getOwner() instanceof net.minecraft.world.entity.player.Player p && victim instanceof net.minecraft.world.entity.LivingEntity target) dev.pvpoverhaul.Arsenal.hit(p,target,self.getPickupItemStackOrigin());
        if(hit) Combat.thrownMaceBurst(self,victim);
        return hit;
    }
    @Inject(method="onHitEntity",at=@At("TAIL"))
    private void pvp$channelingEntityHit(EntityHitResult hit,CallbackInfo ci) {
        TridentCombat.afterEntityHit((ThrownTrident)(Object)this,hit.getEntity());
    }
    @Inject(method="hitBlockEnchantmentEffects",at=@At("TAIL"))
    private void pvp$channelingBlockHit(net.minecraft.server.level.ServerLevel level,BlockHitResult hit,ItemStack stack,CallbackInfo ci) {
        TridentCombat.afterBlockHit((ThrownTrident)(Object)this,level,hit,stack);
    }
    @Inject(method="getWeaponItem",at=@At("RETURN"),cancellable=true)
    private void pvp$meleeOnlyKnockbackAndSharpness(CallbackInfoReturnable<ItemStack> cir) {
        ItemStack weapon=cir.getReturnValue();
        if(!(weapon.getItem() instanceof net.minecraft.world.item.TridentItem)
            ||(Enchantments.level(weapon,"minecraft:knockback")==0&&Enchantments.level(weapon,"minecraft:sharpness")==0))return;
        ItemStack copy=weapon.copy();
        net.minecraft.world.item.enchantment.EnchantmentHelper.updateEnchantments(copy,mutable->mutable.removeIf(holder->
            holder.is(net.minecraft.world.item.enchantment.Enchantments.KNOCKBACK)
                ||holder.is(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS)));
        cir.setReturnValue(copy);
    }
    // Wind Burst is dispatched once at impact; preserve all other native post-hit effects.
    @ModifyArg(method="onHitEntity",at=@At(value="INVOKE",target="Lnet/minecraft/world/item/enchantment/EnchantmentHelper;doPostAttackEffectsWithItemSourceOnBreak(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/item/ItemStack;Ljava/util/function/Consumer;)V"),index=3)
    private ItemStack pvp$skipDuplicateWindBurst(ItemStack stack) { return Combat.withoutThrownWindBurst(stack); }
    @ModifyConstant(method="onHitEntity",constant=@Constant(floatValue=8f))
    private float pvp$thrownDamage(float vanilla) { return Combat.thrownDamage((AbstractArrow)(Object)this,vanilla); }
    @Override public double pvp$getTravelledDistance() { return pvp$travelledDistance; }
}
