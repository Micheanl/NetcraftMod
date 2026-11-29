package com.micheanl.netcraftmod.mixin.gui;

import com.micheanl.netcraftmod.client.gui.Backpack;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
abstract class Slots {
    @Inject(method = "getHoveredSlot(DD)Lnet/minecraft/world/inventory/Slot;", at = @At("HEAD"), cancellable = true)
    private void find(double x, double y, CallbackInfoReturnable<Slot> result) {
        if ((Object) this instanceof Backpack backpack) {
            result.setReturnValue(backpack.slotAt(x, y));
        }
    }
}
