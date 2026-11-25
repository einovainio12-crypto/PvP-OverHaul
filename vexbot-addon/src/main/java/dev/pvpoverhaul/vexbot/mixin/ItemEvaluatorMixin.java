package dev.pvpoverhaul.vexbot.mixin;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vexbot.bot.ai.ItemEvaluator;

@Mixin(value = ItemEvaluator.class, remap = false)
abstract class ItemEvaluatorMixin {
    private static final TagKey<Item> PVPP_SHIELDS = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("pvpplus", "shields"));

    @Inject(method = "isShield", at = @At("RETURN"), cancellable = true, remap = false)
    private static void pvpplus$recognizeShields(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() && stack.is(PVPP_SHIELDS)) cir.setReturnValue(true);
    }
}
