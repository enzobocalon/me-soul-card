package com.mesoulcard.mixins.pprovider;

import appeng.menu.AEBaseMenu;
import appeng.menu.SlotSemantics;
import com.mesoulcard.common.interfaces.IPatternProviderSoulSlotMenu;
import com.mesoulcard.core.Registration;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = AEBaseMenu.class, remap = false)
public abstract class PatternProviderSlotValidationMixin {
    @Inject(method = "isValidForSlot", at = @At("RETURN"), cancellable = true)
    private void meSoulCard$validatePatternProviderUpgrade(Slot slot, ItemStack stack,
            CallbackInfoReturnable<Boolean> cir) {
        AEBaseMenu menu = (AEBaseMenu) (Object) this;
        if (menu instanceof IPatternProviderSoulSlotMenu soulMenu
                && menu.getSlotSemantic(slot) == SlotSemantics.UPGRADE
                && soulMenu.meSoulCard$isSoulSlot(slot) != stack.is(Registration.SOUL_CARD.get())) {
            cir.setReturnValue(false);
        }
    }
}
