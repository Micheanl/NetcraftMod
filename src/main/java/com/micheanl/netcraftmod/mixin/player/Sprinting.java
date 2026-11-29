package com.micheanl.netcraftmod.mixin.player;

import com.micheanl.netcraftmod.client.player.Sprint;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LocalPlayer.class)
abstract class Sprinting {
    @Inject(method = "aiStep", at = @At("HEAD"))
    private void directionalSprint(CallbackInfo callback) {
        Sprint.scan(Minecraft.getInstance(), (LocalPlayer) (Object) this);
    }

    @Inject(method = "canStartSprinting", at = @At("HEAD"), cancellable = true)
    private void doubleTapOnly(CallbackInfoReturnable<Boolean> callback) {
        callback.setReturnValue(false);
    }

    @Inject(method = "shouldStopRunSprinting", at = @At("HEAD"), cancellable = true)
    private void keepDirectionalSprint(CallbackInfoReturnable<Boolean> callback) {
        var player = (LocalPlayer) (Object) this;
        var keys = player.input.keyPresses;
        if (!keys.shift() && (keys.forward() || keys.backward() || keys.left() || keys.right())) {
            callback.setReturnValue(false);
        }
    }
}
