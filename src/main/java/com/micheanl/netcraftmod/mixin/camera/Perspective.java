package com.micheanl.netcraftmod.mixin.camera;

import com.micheanl.netcraftmod.client.camera.View;
import net.minecraft.client.CameraType;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Options.class)
abstract class Perspective {
    @Inject(method = "getCameraType", at = @At("HEAD"), cancellable = true)
    private void forceOverhead(CallbackInfoReturnable<CameraType> result) {
        if (View.active()) {
            result.setReturnValue(CameraType.THIRD_PERSON_BACK);
        }
    }

    @Inject(method = "setCameraType", at = @At("HEAD"), cancellable = true)
    private void keepOverhead(CameraType cameraType, CallbackInfo callback) {
        if (View.active()) {
            callback.cancel();
        }
    }
}
