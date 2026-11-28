package com.micheanl.netcraftmod.mixin.camera;

import com.micheanl.netcraftmod.client.camera.View;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class ViewBob {
    @Inject(method = {"bobView", "bobHurt"}, at = @At("HEAD"), cancellable = true, require = 2)
    private void stabilizeView(CameraRenderState state, PoseStack poseStack, CallbackInfo callback) {
        if (View.active()) {
            callback.cancel();
        }
    }
}
