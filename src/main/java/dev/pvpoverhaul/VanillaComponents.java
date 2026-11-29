package dev.pvpoverhaul;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import net.minecraft.sounds.SoundEvents;
import java.util.Optional;
public final class VanillaComponents {
    public static void initialize() {
        DefaultItemComponentEvents.MODIFY.register(context->context.modify(Items.TRIDENT,builder->builder.set(
            DataComponents.ATTRIBUTE_MODIFIERS,tridentAttributes()).set(DataComponents.ATTACK_RANGE,tridentAttackRange())
            .set(DataComponents.PIERCING_WEAPON,tridentPiercing()).set(DataComponents.ATTACK_ANIMATION,tridentSwing())));
    }
    public static ItemAttributeModifiers tridentAttributes() {
        return ItemAttributeModifiers.builder()
            .add(Attributes.ATTACK_DAMAGE,new AttributeModifier(PvpOverhaul.id("trident_attack_damage"),7,AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND)
            .add(Attributes.ATTACK_SPEED,new AttributeModifier(PvpOverhaul.id("trident_attack_speed"),-2.4,AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND)
            .add(Attributes.ENTITY_INTERACTION_RANGE,new AttributeModifier(PvpOverhaul.id("trident_reach"),1,AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND)
            .build();
    }
    public static AttackRange tridentAttackRange() { return new AttackRange(0,5,0,6,.3f,.5f); }
    public static PiercingWeapon tridentPiercing() {
        return new PiercingWeapon(false,false,Optional.of(SoundEvents.SPEAR_ATTACK),Optional.of(SoundEvents.SPEAR_HIT));
    }
    public static SwingAnimation tridentSwing() { return new SwingAnimation(net.minecraft.world.item.SwingAnimationType.STAB,14); }
    private VanillaComponents() {}
}
