package dev.pvpoverhaul;
import java.util.*;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
public final class Arsenal {
    private static boolean secondary;
    public static void initialize() {
        ServerLivingEntityEvents.AFTER_DAMAGE.register((target,source,base,taken,blocked)->{
            if(source.getEntity() instanceof Player p) {
                boolean directAttack=source.getDirectEntity()==p;
                boolean halberdAttack="halberd".equals(ModItems.KINDS.get(p.getMainHandItem().getItem()))
                    && !(source.getDirectEntity() instanceof Projectile);
                if(!secondary&&blocked&&(directAttack||halberdAttack)) Combat.weaponShieldStun(p,target);
                if(!secondary&&directAttack&&!blocked&&taken>0)hit(p,target,p.getMainHandItem());
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((victim,source)->{
            if(source.getEntity() instanceof Player&&victim instanceof net.minecraft.world.entity.monster.Monster&&victim.getRandom().nextFloat()<.05f)
                victim.spawnAtLocation((ServerLevel)victim.level(),new ItemStack(ModItems.COMBAT_CACHE));
        });
    }
    public static void freeze(LivingEntity target,int level){target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,40+20*level,Math.min(2,level-1)));target.setTicksFrozen(Math.max(target.getTicksFrozen(),80+20*level));}
    public static void hit(Player p,LivingEntity target,ItemStack weapon) {
        if(!(p.level() instanceof ServerLevel level)||secondary||target instanceof Player other&&!p.canHarmPlayer(other))return;
        String kind=ModItems.KINDS.getOrDefault(weapon.getItem(),"");
        int ice=Enchantments.level(weapon,"ice_aspect");if(ice>0)freeze(target,ice);
        if(ModItems.isKnife(weapon)&&Enchantments.level(weapon,"minecraft:flame")>0)target.igniteForSeconds(4);
        int leech=Enchantments.level(weapon,"leeching");if(leech>0)p.heal(.5f*leech);
        int stun=Enchantments.level(weapon,"stunning");if(stun>0&&p.getRandom().nextFloat()<.1f*stun)target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,20+10*stun,3));
        if(kind.equals("hammer")){target.push(0,.25,0);target.syncVelocity=true;}
        int chain=Enchantments.level(weapon,"chaining");
        if(chain>0||kind.equals("scythe")){
            secondary=true;
            try {
                int chained=0;
                boolean scythe=kind.equals("scythe");
                var look=p.getLookAngle();
                for(LivingEntity next:level.getEntitiesOfClass(LivingEntity.class,target.getBoundingBox().inflate(3))) {
                    if(next==p||next==target||!next.isAlive()||next.isSpectator()||p.isAlliedTo(next)
                        ||next instanceof Player other&&!p.canHarmPlayer(other)||!p.hasLineOfSight(next))continue;
                    double dx=next.getX()-p.getX(),dz=next.getZ()-p.getZ();
                    // Broad forward half-circle, bounded vertically and by actual distance.
                    boolean sweep=scythe && dx*dx+dz*dz<=4.5*4.5 && Math.abs(next.getY()-p.getY())<=2
                        && dx*look.x+dz*look.z>=0;
                    if(sweep) next.hurtServer(level,p.damageSources().playerAttack(p),3);
                    else if(chained<chain) { chained++;next.hurtServer(level,p.damageSources().playerAttack(p),2); }
                }
            } finally { secondary=false; }
        }
    }
    private static void message(Player p,String text){if(p instanceof ServerPlayer server)server.sendOverlayMessage(net.minecraft.network.chat.Component.literal(text));}
    /** Offhand sheath takes priority, then the first sheath in the main inventory. */
    public static boolean swapHeldWeapon(ServerPlayer p) {
        if(p.containerMenu!=p.inventoryMenu) return false;
        ItemStack sheath=p.getOffhandItem();
        if(!sheath.is(ModItems.SHEATH)) {
            sheath=ItemStack.EMPTY;
            for(int slot=0;slot<36;slot++) {
                ItemStack candidate=p.getInventory().getItem(slot);
                if(candidate.is(ModItems.SHEATH)&&candidate!=p.getMainHandItem()) { sheath=candidate;break; }
            }
        }
        return !sheath.isEmpty() && swapSheath(p,sheath,InteractionHand.MAIN_HAND);
    }
    private static boolean sheathWeapon(ItemStack stack) {
        return stack.isEmpty() || stack.getCount()==1 && (WeaponEntities.TYPES.containsKey(stack.getItem()) || stack.is(Items.TRIDENT));
    }
    /** All validation precedes mutation; copies retain names, durability and enchantments. */
    private static boolean swapSheath(Player p,ItemStack sheath,InteractionHand hand) {
        ItemStack held=p.getItemInHand(hand);
        var contents=sheath.getOrDefault(DataComponents.CONTAINER,ItemContainerContents.EMPTY)
            .itemCopies().filter(stack->!stack.isEmpty()).toList();
        if(sheath==held || !sheathWeapon(held) || contents.size()>1) return false;
        ItemStack stored=contents.isEmpty()?ItemStack.EMPTY:contents.getFirst();
        if(!sheathWeapon(stored)) return false;
        p.stopUsingItem();
        sheath.set(DataComponents.CONTAINER,held.isEmpty()?ItemContainerContents.EMPTY:ItemContainerContents.fromItems(List.of(held.copy())));
        p.setItemInHand(hand,stored.copy());
        p.getInventory().setChanged();
        p.inventoryMenu.broadcastChanges();
        return true;
    }
    public static InteractionResult use(Player p,Level world,InteractionHand hand){
        ItemStack s=p.getItemInHand(hand);
        if("flail".equals(ModItems.KINDS.get(s.getItem()))) {
            if(p.isShiftKeyDown() && Enchantments.level(s,"throwable")>0) return InteractionResult.PASS;
            boolean casting=p.fishing==null;
            InteractionResult result=s.getItem().use(world,p,hand);
            if(casting && world instanceof ServerLevel && p.fishing!=null)
                ((WeaponEntities.FlailHookVisual)p.fishing).pvp$setFlail(s);
            return result;
        }
        if(hand!=InteractionHand.MAIN_HAND)return InteractionResult.PASS;
        if(s.is(ModItems.SHEATH)){
            if(world instanceof ServerLevel){
                if(!swapSheath(p,s,InteractionHand.OFF_HAND)) return InteractionResult.FAIL;
            }return InteractionResult.SUCCESS;
        }
        if(s.is(ModItems.STORM_CORE)){
            ItemStack hammer=p.getOffhandItem();if(!HammerItem.acceptsStormCore(hammer)||Enchantments.level(hammer,"minecraft:riptide")>=3)return InteractionResult.FAIL;
            if(world instanceof ServerLevel){s.consume(1,p);if(p.getRandom().nextFloat()<.05f){
                for(String name:List.of("throwable","minecraft:loyalty","minecraft:channeling","minecraft:riptide")){
                    var key=ResourceKey.create(Registries.ENCHANTMENT,name.contains(":")?net.minecraft.resources.Identifier.parse(name):PvpOverhaul.id(name));
                    hammer.enchant(p.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key),(name.endsWith("loyalty")||name.endsWith("riptide"))?3:1);
                }message(p,"The storm answers. Your hammer now commands the storm.");
            }else message(p,"The storm core fades. Try another core.");}return InteractionResult.SUCCESS;
        }
        if(s.is(ModItems.HEALING_TOTEM)){
            if(p.getHealth()>=p.getMaxHealth())return InteractionResult.FAIL;
            if(world instanceof ServerLevel){p.heal(8);s.hurtAndBreak(1,p,EquipmentSlot.MAINHAND);p.getCooldowns().addCooldown(s,600);}return InteractionResult.SUCCESS;
        }
        if(s.is(ModItems.COMBAT_CACHE)){
            if(world instanceof ServerLevel){s.consume(1,p);Item reward=p.getRandom().nextFloat()<.02f?ModItems.STORM_CORE:new ArrayList<>(ModItems.ARSENAL.values()).get(p.getRandom().nextInt(ModItems.ARSENAL.size()));ItemStack prize=new ItemStack(reward);if(!p.getInventory().add(prize))p.spawnAtLocation((ServerLevel)world,prize);}return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }
    private Arsenal(){}
}
