package dev.pvpoverhaul;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class TridentCombat {
    public static final String SAFE_LIGHTNING_TAG="pvpplus_non_destructive";
    private static final float WATER_DAMAGE_BONUS=2.5f;
    private static final double WATER_ATTACK_SPEED_BONUS=.5;
    private static final int SAFE_FALL_TICKS=60;

    public static void initialize() {
        ServerTickEvents.END_SERVER_TICK.register(server->{
            for(ServerLevel level:server.getAllLevels())for(ServerPlayer player:level.players()) {
                AttributeInstance attackSpeed=player.getAttribute(Attributes.ATTACK_SPEED);
                if(attackSpeed==null)continue;
                boolean active=player.isInWater()&&player.getMainHandItem().getItem() instanceof TridentItem;
                if(active) {
                    if(!attackSpeed.hasModifier(PvpOverhaul.id("trident_water_speed")))
                        attackSpeed.addTransientModifier(new AttributeModifier(PvpOverhaul.id("trident_water_speed"),WATER_ATTACK_SPEED_BONUS,Operation.ADD_VALUE));
                } else attackSpeed.removeModifier(PvpOverhaul.id("trident_water_speed"));
            }
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((target,source,baseDamage,damageTaken,blocked)->{
            if(!(target.level() instanceof ServerLevel level)||damageTaken<=0||blocked)return;
            ItemStack weapon=weaponFrom(source);
            if(weapon.isEmpty()||!(weapon.getItem() instanceof TridentItem)
                ||!(source.getEntity() instanceof LivingEntity attacker)
                ||(!attacker.isInWater()&&!target.isInWater()))return;
            Vec3 position=target.position().add(0,target.getBbHeight()*.5,0);
            level.sendParticles(ParticleTypes.SPLASH,position.x,position.y,position.z,12,.35,.3,.35,.08);
            level.sendParticles(ParticleTypes.FALLING_WATER,position.x,position.y,position.z,8,.25,.25,.25,.02);
        });
    }

    public static float meleeDamage(LivingEntity attacker,float damage) {
        return attacker.isInWater()&&attacker.getMainHandItem().getItem() instanceof TridentItem
            ? damage+WATER_DAMAGE_BONUS:damage;
    }

    public static float launchSpeed(ItemStack weapon,float vanilla) {
        int level=Enchantments.level(weapon,"minecraft:impaling");
        return vanilla+Math.min(1.0f,Math.max(0,level)*.15f);
    }

    public static float thrownDamage(ThrownTrident projectile,float vanilla) {
        ItemStack weapon=projectile.getPickupItemStackOrigin();
        int level=Enchantments.level(weapon,"minecraft:impaling");
        if(level<=0)return vanilla;
        double distance=((TridentFlightData)projectile).pvp$getTravelledDistance();
        return vanilla+(float)(2.5*level*Math.min(1,Math.max(0,distance)/20));
    }

    public static void afterEntityHit(ThrownTrident projectile,Entity target) {
        if(!(projectile.level() instanceof ServerLevel level))return;
        ItemStack weapon=projectile.getPickupItemStackOrigin();
        int enchantmentLevel=Enchantments.level(weapon,"minecraft:channeling");
        if(enchantmentLevel<=0||!shouldChannel(level,target.blockPosition(),enchantmentLevel))return;
        summonLightning(level,projectile,target.position());
    }

    public static void afterBlockHit(ThrownTrident projectile,ServerLevel level,BlockHitResult hit,ItemStack weapon) {
        int enchantmentLevel=Enchantments.level(weapon,"minecraft:channeling");
        BlockPos position=hit.getBlockPos();
        if(enchantmentLevel<=0||!position.equals(position)
            ||!level.canSeeSky(position.above())||!shouldChannel(level,position,enchantmentLevel))return;
        summonLightning(level,projectile,Vec3.atBottomCenterOf(position.above()));
    }

    private static boolean shouldChannel(ServerLevel level,BlockPos position,int enchantmentLevel) {
        if(level.isThundering())return true;
        float chance=level.isRainingAt(position)
            ?Math.min(1,.2f+.2f*(enchantmentLevel-1))
            :Math.min(1,.1f+.1f*(enchantmentLevel-1));
        return level.getRandom().nextFloat()<chance;
    }

    private static void summonLightning(ServerLevel level,ThrownTrident projectile,Vec3 position) {
        EntityType<? extends LightningBolt> lightningType =
            (EntityType<? extends LightningBolt>)BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("lightning_bolt"));
        LightningBolt lightning=new LightningBolt(lightningType,level);
        lightning.setPos(position);
        lightning.addTag(SAFE_LIGHTNING_TAG);
        if(projectile.getOwner() instanceof ServerPlayer player)lightning.setCause(player);
        level.addFreshEntity(lightning);
    }

    private static ItemStack weaponFrom(DamageSource source) {
        if(source.getDirectEntity() instanceof ThrownTrident projectile)return projectile.getPickupItemStackOrigin();
        if(source.getEntity() instanceof LivingEntity attacker) {
            ItemStack mainHand=attacker.getItemBySlot(EquipmentSlot.MAINHAND);
            if(mainHand.getItem() instanceof TridentItem)return mainHand;
            ItemStack offHand=attacker.getItemBySlot(EquipmentSlot.OFFHAND);
            if(offHand.getItem() instanceof TridentItem)return offHand;
        }
        return ItemStack.EMPTY;
    }

    private TridentCombat() {}
}
