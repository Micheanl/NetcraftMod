package com.micheanl.netcraftmod.mixin.camera;

import com.micheanl.netcraftmod.client.camera.View;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
abstract class Position {
    @Shadow
    protected abstract void setRotation(float yaw, float pitch, float roll);

    @Inject(method = "alignWithEntity(F)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"))
    private void pointDown(float partialTicks, CallbackInfo callback) {
        if (View.controls((Camera) (Object) this)) {
            setRotation(View.yaw(), View.pitch(), 0.0F);
        }
    }

    @Inject(method = "getMaxZoom(F)F", at = @At("RETURN"), cancellable = true)
    private void smoothClearance(float requested, CallbackInfoReturnable<Float> result) {
        float clipped = result.getReturnValueF();
        float distance = View.follow((Camera) (Object) this, requested, clipped);
        if (distance != clipped) {
            result.setReturnValue(distance);
        }
    }
}
