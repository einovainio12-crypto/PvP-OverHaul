package dev.pvpoverhaul.vexbot.mixin;

import dev.pvpoverhaul.vexbot.VexBotWeaponTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vexbot.bot.ai.WeaponSelector;

@Mixin(value = WeaponSelector.class, remap = false)
abstract class WeaponSelectorMixin {
    @Inject(method = "getType", at = @At("RETURN"), cancellable = true, remap = false)
    private static void pvpplus$recognizeWeapons(ItemStack stack, CallbackInfoReturnable<WeaponSelector.WeaponType> cir) {
        if (stack.isEmpty()) return;
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        WeaponSelector.WeaponType adapted = VexBotWeaponTypes.adapt(
            cir.getReturnValue(), id.getNamespace(), id.getPath(),
            stack.getItem() instanceof BowItem, stack.getItem() instanceof CrossbowItem, stack.is(ItemTags.SPEARS));
        if (adapted != cir.getReturnValue()) cir.setReturnValue(adapted);
    }
}
