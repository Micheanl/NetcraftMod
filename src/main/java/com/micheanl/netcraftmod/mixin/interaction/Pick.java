package com.micheanl.netcraftmod.mixin.interaction;

import com.micheanl.netcraftmod.client.interaction.Targeting;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class Pick {
    @Inject(method = "pick(F)V", at = @At("HEAD"), cancellable = true)
    private void aimFromCursor(float partialTick, CallbackInfo callback) {
        if (Targeting.update((Minecraft) (Object) this, partialTick)) {
            callback.cancel();
        }
    }
}
