package dev.pvpoverhaul.test;
import dev.pvpoverhaul.*;
import java.nio.file.Path;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemContainerContents;
import com.mojang.serialization.JsonOps;
public final class ArsenalChecks {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void run(HolderLookup.Provider provider,Path path){
        Item hellfork=BuiltInRegistries.ITEM.getValue(PvpOverhaul.id("hellfork"));
        check(BuiltInRegistries.ITEM.getKey(hellfork).equals(PvpOverhaul.id("hellfork")),"Hellfork must use the PvP+ command namespace");
        check(ModItems.ALL.contains(hellfork),"Hellfork missing from the Combat creative tab items");
        check(!ThrownItemVisual.usesItemModel(new ItemStack(hellfork)),"Hellfork projectiles should use the native trident model");
        check(!ThrownItemVisual.usesItemModel(Items.TRIDENT.getDefaultInstance()),"Trident projectiles should use the native trident model");
        ItemStack hellforkStack=new ItemStack(hellfork);
        check(hellforkStack.get(DataComponents.ATTACK_ANIMATION).type()==net.minecraft.world.item.SwingAnimationType.STAB,"Hellfork attack should use the trident stab animation");
        check(Enchantments.level(hellforkStack,"minecraft:riptide")==0,"Hellfork must not force Riptide");
        var registry=provider.lookupOrThrow(Registries.ENCHANTMENT);
        for(String name:new String[]{"minecraft:loyalty","minecraft:channeling"}){
            var enchantment=registry.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT,Identifier.parse(name)));
            check(enchantment.value().getSupportedItems().contains(hellfork.builtInRegistryHolder()),"Hellfork cannot take "+name);
        }
        var channeling=registry.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.CHANNELING);
        check(channeling.value().getMaxLevel()==3,"Channeling should have three levels");
        var riptide=registry.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.RIPTIDE);
        check(riptide.value().getSupportedItems().contains(hellfork.builtInRegistryHolder()),"Hellfork cannot take Riptide");
        var soulFire=registry.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT,PvpOverhaul.id("soul_fire")));
        check(soulFire.value().getSupportedItems().contains(hellfork.builtInRegistryHolder()),"Hellfork cannot take Soulfire");
        check(Items.TRIDENT.getDefaultInstance().get(DataComponents.PIERCING_WEAPON)!=null,"Trident is missing spear attacks");
        check(Items.TRIDENT.getDefaultInstance().get(DataComponents.ATTACK_ANIMATION).type()==net.minecraft.world.item.SwingAnimationType.STAB,"Trident attack should stab");
        check(Items.TRIDENT.getDefaultInstance().get(DataComponents.ATTACK_RANGE).maxReach()==5,"Trident attack reach was not updated");
        check(ModItems.ARSENAL.size()==28,"Four weapon kinds across seven materials");
        var unique=new java.util.HashSet<>(WeaponEntities.TYPES.values());
        check(unique.size()==WeaponEntities.TYPES.size(),"Weapon types share a registry ID");
        for(var entry:ModItems.ARSENAL.entrySet()){
            var type=WeaponEntities.TYPES.get(entry.getValue());check(type!=null,"Missing dedicated projectile "+entry.getKey());
            check(!BuiltInRegistries.ENTITY_TYPE.getKey(type).equals(BuiltInRegistries.ENTITY_TYPE.getKey(EntityTypes.TRIDENT)),"Weapon still registered as trident");
            ItemStack s=new ItemStack(entry.getValue());check(ThrownItemVisual.usesItemModel(s),"Missing original item model");
            check(Combat.thrownBaseDamage(s,8)>=3,"Missing thrown base damage");
        }
        for(Item item:new Item[]{Items.MACE,Items.IRON_AXE,Items.IRON_SWORD,Items.DIAMOND_SPEAR})check(WeaponEntities.TYPES.containsKey(item),"Missing native weapon entity");
        var flame=registry.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT,Identifier.withDefaultNamespace("flame")));
        for(Item item:ModItems.KNIVES.values())check(flame.value().getSupportedItems().contains(item.builtInRegistryHolder()),"Knife cannot take Flame");
        check(flame.value().getSupportedItems().contains(ModItems.STONE_KNIFE.builtInRegistryHolder()),"Stone knife Flame missing");
        var hammer=new ItemStack(ModItems.ARSENAL.get("netherite_hammer"));
        for(String n:new String[]{"pvpplus:throwable","minecraft:loyalty","minecraft:channeling","minecraft:riptide"}){
            var e=registry.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT,Identifier.parse(n)));check(e.value().getSupportedItems().contains(hammer.getItem().builtInRegistryHolder()),"Storm hammer rejects "+n);hammer.enchant(e,(n.endsWith("loyalty")||n.endsWith("riptide"))?3:1);
        }
        check(HammerItem.awakened(hammer),"Storm Core hammer cannot use dry Riptide");
        for(var entry:ModItems.ARSENAL.entrySet()) if(entry.getKey().endsWith("_halberd")) {
            ItemStack h=new ItemStack(entry.getValue());
            check(h.get(DataComponents.KINETIC_WEAPON)!=null,"Halberd missing spear secondary attack");
            check(h.get(DataComponents.PIERCING_WEAPON)==null,"Halberd primary must swing, not stab");
            check(h.getUseAnimation()==ItemUseAnimation.SPEAR,"Halberd missing spear animation");
        }
        for(Tier tier:Tier.values()) {
            Item bow=ModItems.BOWS.get(tier);
            if(bow!=null)check(Skills.canTargetLock(new ItemStack(bow))==(tier==Tier.IRON||tier==Tier.DIAMOND||tier==Tier.NETHERITE),"Incorrect Target Lock bow tier");
            Item crossbow=ModItems.CROSSBOWS.get(tier);
            if(crossbow!=null)check(!Skills.canTargetLock(new ItemStack(crossbow)),"Crossbow can Target Lock");
        }
        var pole=registry.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT,PvpOverhaul.id("pole_jump")));
        for(var entry:ModItems.ARSENAL.entrySet()) {
            if(entry.getKey().endsWith("_halberd"))check(pole.value().getSupportedItems().contains(entry.getValue().builtInRegistryHolder()),"Halberd cannot take Pole Jump");
            if(entry.getKey().endsWith("_flail")) {
                check(entry.getValue() instanceof FishingRodItem,"Flail cannot cast/reel");
                double reach=entry.getValue().getDefaultInstance().get(DataComponents.ATTRIBUTE_MODIFIERS).compute(net.minecraft.world.entity.ai.attributes.Attributes.ENTITY_INTERACTION_RANGE,3,net.minecraft.world.entity.EquipmentSlot.MAINHAND);
                check(reach==4.5,"Flail range incorrect");
            }
        }
        ItemStack mace=new ItemStack(Items.MACE);
        var wind=registry.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.WIND_BURST);mace.enchant(wind,3);
        check(Combat.thrownBaseDamage(mace,0)>=6,"Thrown mace lacks damage");
        check(Enchantments.level(Combat.withoutThrownWindBurst(mace),"minecraft:wind_burst")==0 && Enchantments.level(mace,"minecraft:wind_burst")==3,"Wind Burst suppression modified original weapon");
        check(Enchantments.level(hammer,"minecraft:riptide")==3,"Storm Core must grant Riptide III");
        System.out.println("PVP_BOW_ONLY_TARGET_LOCK_FLAIL_RANGE_ROD_HALBERD_POLE_MACE_AND_RIPTIDE_III_PASSED");
        hammer.setDamageValue(71);hammer.set(DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("Storm hammer"));
        ItemStack sheath=new ItemStack(ModItems.SHEATH);sheath.set(DataComponents.CONTAINER,ItemContainerContents.fromItems(java.util.List.of(hammer)));
        var ops=provider.createSerializationContext(JsonOps.INSTANCE);ItemStack loaded=ItemStack.CODEC.parse(ops,ItemStack.CODEC.encodeStart(ops,sheath).getOrThrow()).getOrThrow();
        check(ItemStack.isSameItemSameComponents(hammer,loaded.get(DataComponents.CONTAINER).itemCopies().findFirst().orElseThrow()),"Sheath lost weapon components");
        var ice=new ItemStack(BuiltInRegistries.ITEM.getValue(PvpOverhaul.id("ice_arrow")));check(ProjectileWeaponItem.ARROW_ONLY.test(ice),"Ice arrow absent from native ammunition tag");
        check(Ammo.supported(Tier.IRON,ice,false)&&!Ammo.supported(Tier.COPPER,ice,false),"Ice tier bounds incorrect");
        System.out.println("PVP_ARSENAL_28_WEAPONS_UNIQUE_ENTITIES_FLAME_STORM_SHEATH_AND_ICE_PASSED");
    }
}
