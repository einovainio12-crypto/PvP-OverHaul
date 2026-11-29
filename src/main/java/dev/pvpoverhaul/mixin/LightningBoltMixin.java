package dev.pvpoverhaul.mixin;

import dev.pvpoverhaul.TridentCombat;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LightningBolt.class)
public abstract class LightningBoltMixin {
    @Shadow private void spawnFire(int attempts) {}

    @Redirect(method="tick",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LightningBolt;spawnFire(I)V"))
    private void pvp$doNotSetFire(LightningBolt bolt,int attempts) {
        if(!bolt.entityTags().contains(TridentCombat.SAFE_LIGHTNING_TAG))spawnFire(attempts);
    }

    @Redirect(method="tick",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/Entity;thunderHit(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LightningBolt;)V"))
    private void pvp$protectDroppedItems(Entity entity,ServerLevel level,LightningBolt bolt) {
        if(bolt.entityTags().contains(TridentCombat.SAFE_LIGHTNING_TAG)&&entity instanceof ItemEntity)return;
        entity.thunderHit(level,bolt);
    }
}
